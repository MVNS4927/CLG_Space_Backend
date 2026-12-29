package com.clgspace.service;

public interface StorageService {
    record Stored(String path, String contentType) {}
    Stored saveImage(org.springframework.web.multipart.MultipartFile file);
    byte[] read(String path);
}
