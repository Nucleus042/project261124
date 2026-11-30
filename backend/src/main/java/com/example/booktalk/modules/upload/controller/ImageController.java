package com.example.booktalk.modules.upload.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 开发期图片读取：/images/{yyyyMM}/{filename}
 * 生产环境该路径由 Nginx 直接映射上传目录，不会进入后端。
 */
@RestController
public class ImageController {

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @GetMapping("/images/{folder}/{filename:.+}")
    public ResponseEntity<Resource> image(@PathVariable String folder, @PathVariable String filename) {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path file = root.resolve(folder).resolve(filename).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        String contentType;
        try {
            contentType = Files.probeContentType(file);
        } catch (Exception e) {
            contentType = null;
        }
        MediaType mediaType = contentType == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(contentType);
        return ResponseEntity.ok().contentType(mediaType).body(new FileSystemResource(file));
    }
}
