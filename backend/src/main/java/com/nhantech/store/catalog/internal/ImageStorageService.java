package com.nhantech.store.catalog.internal;

import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
class ImageStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
        "image/png", "image/jpeg", "image/webp"
    );

    private final Path productsDir;

    ImageStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.productsDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("products");
    }

    String storeProductImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_FILE_UPLOAD, "Vui lòng chọn tệp ảnh hợp lệ");
        }

        String contentType = file.getContentType() != null
            ? file.getContentType().toLowerCase(Locale.ROOT)
            : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new AppException(ErrorCode.INVALID_FILE_UPLOAD, "Chỉ hỗ trợ định dạng PNG, JPG hoặc WEBP");
        }

        String ext = extractExtension(file.getOriginalFilename(), contentType);
        String filename = UUID.randomUUID() + "." + ext;

        try {
            Files.createDirectories(productsDir);
            Path target = productsDir.resolve(filename).normalize();
            if (!target.startsWith(productsDir)) {
                throw new AppException(ErrorCode.INVALID_FILE_UPLOAD, "Đường dẫn tệp không hợp lệ");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/products/" + filename;
        } catch (IOException ex) {
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Không thể lưu tệp hình ảnh");
        }
    }

    void deleteLocalIfManaged(String imageUrl) {
        if (!StringUtils.hasText(imageUrl) || !imageUrl.startsWith("/uploads/products/")) {
            return;
        }
        String filename = imageUrl.substring("/uploads/products/".length());
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return;
        }
        try {
            Files.deleteIfExists(productsDir.resolve(filename).normalize());
        } catch (IOException ignored) {
            // Best-effort cleanup
        }
    }

    private String extractExtension(String originalFilename, String contentType) {
        if (StringUtils.hasText(originalFilename) && originalFilename.contains(".")) {
            String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1)
                .toLowerCase(Locale.ROOT);
            if (ALLOWED_EXTENSIONS.contains(ext)) {
                return ext;
            }
        }
        return switch (contentType) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
    }
}
