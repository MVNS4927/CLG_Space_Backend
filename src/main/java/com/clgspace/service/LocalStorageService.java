package com.clgspace.service;

import com.clgspace.exception.ApiException;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LocalStorageService implements StorageService {
    private final Path root;
    public LocalStorageService(@Value("${app.storage-dir}") String dir) throws IOException {
        root = Files.createDirectories(Path.of(dir).toAbsolutePath().normalize());
    }
    /** Type is decided by the file's first bytes, never by its name or the browser's header. */
    public Stored saveImage(MultipartFile file) {
        try {
            byte[] b = file.getBytes();
            boolean jpg = b.length > 3 && (b[0] & 0xff) == 0xff && (b[1] & 0xff) == 0xd8 && (b[2] & 0xff) == 0xff;
            boolean png = b.length > 8 && (b[0] & 0xff) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            if (!jpg && !png) throw ApiException.bad("Only JPG and PNG images are allowed");
            String name = UUID.randomUUID() + (jpg ? ".jpg" : ".png");
            Files.write(root.resolve(name), b);
            return new Stored(name, jpg ? "image/jpeg" : "image/png");
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    public byte[] read(String path) {
        try {
            Path p = root.resolve(path).normalize();
            if (!p.startsWith(root)) throw ApiException.notFound();
            return Files.readAllBytes(p);
        } catch (IOException e) { throw ApiException.notFound(); }
    }
}
