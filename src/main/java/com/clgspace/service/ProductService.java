package com.clgspace.service;

import com.clgspace.dto.Dtos.*;
import com.clgspace.entity.*;
import com.clgspace.enums.Enums.*;
import com.clgspace.exception.ApiException;
import com.clgspace.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class ProductService {
    public record File(byte[] data, String contentType) {}
    private final ProductRepository products;
    private final ProductImageRepository images;
    private final StorageService storage;
    private final NotificationService notify;

    public ProductService(ProductRepository p, ProductImageRepository i, StorageService s, NotificationService n) {
        products = p; images = i; storage = s; notify = n;
    }

    public static void requireActive(User u) {
        if (u.status != UserStatus.ACTIVE) throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "Your College ID is awaiting admin approval");
    }

    public ProductView view(Product p) {
        return new ProductView(p.id, p.name, p.category, p.price, p.description, p.condition, p.status, p.rejectionReason,
                p.seller.id, p.seller.firstName + " " + p.seller.lastName, p.seller.department,
                images.findByProductIdOrderById(p.id).stream().map(i -> new ImageView(i.id, i.warranty)).toList());
    }

    private static boolean canSee(Product p, User u) {
        return (p.status == ProductStatus.APPROVED && !p.deleted) || (u != null && (u.isAdmin() || u.id.equals(p.seller.id)));
    }

    @Transactional(readOnly = true)
    public Page<ProductView> browse(String q, Category c, Condition cond, BigDecimal min, BigDecimal max, String sort, int page) {
        Sort s = switch (sort) {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            default -> Sort.by("id").descending();
        };
        return products.search(ProductStatus.APPROVED, q, c, cond, min, max, PageRequest.of(Math.max(page, 0), 12, s)).map(this::view);
    }

    @Transactional(readOnly = true)
    public ProductView get(Long id, User u) {
        return view(products.findById(id).filter(p -> canSee(p, u)).orElseThrow(ApiException::notFound));
    }

    @Transactional(readOnly = true)
    public Page<ProductView> mine(User u, int page) {
        return products.findBySellerIdAndDeletedFalse(u.id, PageRequest.of(Math.max(page, 0), 12, Sort.by("id").descending())).map(this::view);
    }

    public ProductView create(User u, ProductForm f, List<MultipartFile> photos, List<MultipartFile> warranty) {
        requireActive(u);
        if (photos.isEmpty() || photos.size() > 5 || warranty.size() > 3) throw ApiException.bad("Add 1-5 photos and at most 3 warranty images");
        var p = new Product();
        p.seller = u;
        apply(p, f);
        products.save(p);
        save(p, photos, false);
        save(p, warranty, true);
        notify.admins("New listing to review: " + p.name);
        notify.send(u.id, "Listing submitted: " + p.name, "/dashboard");
        return view(p);
    }

    /** Editing any listing sends it back for approval. */
    public ProductView update(User u, Long id, ProductForm f) {
        requireActive(u);
        var p = products.lockById(id).filter(x -> !x.deleted).orElseThrow(ApiException::notFound);
        if (!p.seller.id.equals(u.id)) throw ApiException.forbidden();
        if (p.status == ProductStatus.RESERVED || p.status == ProductStatus.SOLD) throw ApiException.conflict("A reserved or sold item cannot be edited");
        apply(p, f);
        notify.admins("Edited listing to review: " + p.name);
        return view(p);
    }

    private void apply(Product p, ProductForm f) {
        p.name = f.name(); p.category = f.category(); p.price = f.price(); p.description = f.description(); p.condition = f.condition();
        p.status = ProductStatus.PENDING_APPROVAL; p.rejectionReason = null;
    }

    private void save(Product p, List<MultipartFile> files, boolean warranty) {
        for (var file : files) {
            var stored = storage.saveImage(file);
            var i = new ProductImage();
            i.productId = p.id; i.path = stored.path(); i.contentType = stored.contentType(); i.warranty = warranty;
            images.save(i);
        }
    }

    @Transactional(readOnly = true)
    public File image(Long imageId, User u) {
        var i = images.findById(imageId).orElseThrow(ApiException::notFound);
        products.findById(i.productId).filter(p -> canSee(p, u)).orElseThrow(ApiException::notFound);
        return new File(storage.read(i.path), i.contentType);
    }

    @Transactional(readOnly = true)
    public Page<ProductView> byStatus(ProductStatus status, int page) {
        return products.search(status, "", null, null, null, null, PageRequest.of(Math.max(page, 0), 20, Sort.by("id"))).map(this::view);
    }

    public void decide(User admin, Long id, boolean approve, String reason) {
        var p = products.lockById(id).orElseThrow(ApiException::notFound);
        if (p.status != ProductStatus.PENDING_APPROVAL) throw ApiException.conflict("This listing is not waiting for review");
        if (!approve && (reason == null || reason.isBlank())) throw ApiException.bad("Give a reason for rejection");
        p.status = approve ? ProductStatus.APPROVED : ProductStatus.REJECTED;
        p.rejectionReason = approve ? null : reason;
        notify.send(p.seller.id, p.name + (approve ? " was approved" : " was rejected: " + reason), "/dashboard");
        notify.audit(admin, approve ? "APPROVE_PRODUCT" : "REJECT_PRODUCT", "product:" + id);
    }
}
