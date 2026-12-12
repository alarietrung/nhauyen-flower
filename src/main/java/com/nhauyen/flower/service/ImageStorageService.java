package com.nhauyen.flower.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif"
    );

    private final Path uploadRoot;

    public ImageStorageService(@Value("${app.upload.dir:uploads/images}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn tệp hình ảnh hợp lệ.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Kích thước ảnh vượt quá giới hạn 5MB.");
        }

        String extension = extractSafeExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Định dạng ảnh không hợp lệ. Chỉ hỗ trợ JPG, PNG, WEBP, GIF.");
        }

        String contentType = file.getContentType();
        if (!StringUtils.hasText(contentType) || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Content-Type không hợp lệ cho tệp hình ảnh.");
        }

        byte[] bytes = file.getBytes();
        if (!hasValidImageSignature(bytes, extension)) {
            throw new IllegalArgumentException("Nội dung tệp không phải hình ảnh hợp lệ.");
        }

        Files.createDirectories(uploadRoot);
        String generatedName = UUID.randomUUID() + "." + extension;
        Path targetPath = uploadRoot.resolve(generatedName).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new SecurityException("Đường dẫn lưu tệp không hợp lệ.");
        }

        Files.write(targetPath, bytes);
        return generatedName;
    }

    private String extractSafeExtension(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            return "";
        }
        String fileName = Paths.get(originalFilename).getFileName().toString();
        int dotIdx = fileName.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
    }

    private boolean hasValidImageSignature(byte[] bytes, String extension) {
        if (bytes == null || bytes.length < 12) {
            return false;
        }
        if ("webp".equals(extension)) {
            // RIFF....WEBP
            return bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
        }
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            if ((bytes[0] & 0xFF) != 0xFF || (bytes[1] & 0xFF) != 0xD8 || (bytes[2] & 0xFF) != 0xFF) {
                return false;
            }
        } else if ("png".equals(extension)) {
            if ((bytes[0] & 0xFF) != 0x89 || bytes[1] != 'P' || bytes[2] != 'N' || bytes[3] != 'G') {
                return false;
            }
        } else if ("gif".equals(extension)) {
            if (bytes[0] != 'G' || bytes[1] != 'I' || bytes[2] != 'F') {
                return false;
            }
        }
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
            return img != null && img.getWidth() > 0 && img.getHeight() > 0;
        } catch (IOException e) {
            return false;
        }
    }
}
