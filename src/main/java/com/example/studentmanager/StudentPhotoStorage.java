package com.example.studentmanager;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Component
public class StudentPhotoStorage {
    private static final Path UPLOAD_DIRECTORY = Path.of("uploads", "students").toAbsolutePath().normalize();
    private static final Map<String, String> EXTENSIONS = Map.of(
        "image/jpeg", ".jpg",
        "image/png", ".png"
    );

    public String store(MultipartFile photo) {
        String extension = EXTENSIONS.get(photo.getContentType());
        if (extension == null) {
            throw new IllegalArgumentException("Ảnh đại diện chỉ hỗ trợ định dạng JPG, PNG hoặc WebP.");
        }

        try (InputStream input = photo.getInputStream()) {
            if (ImageIO.read(input) == null) {
                throw new IllegalArgumentException("Tệp tải lên không phải ảnh hợp lệ.");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Không thể đọc ảnh đại diện", exception);
        }

        String filename = UUID.randomUUID() + extension;
        Path destination = UPLOAD_DIRECTORY.resolve(filename).normalize();
        if (!destination.getParent().equals(UPLOAD_DIRECTORY)) {
            throw new IllegalStateException("Đường dẫn lưu ảnh không hợp lệ.");
        }
        try {
            Files.createDirectories(UPLOAD_DIRECTORY);
            try (InputStream input = photo.getInputStream()) {
                Files.copy(input, destination);
            }
            return "/uploads/students/" + filename;
        } catch (IOException exception) {
            throw new IllegalStateException("Không thể lưu ảnh đại diện", exception);
        }
    }

    public static String resourceLocation() {
        return UPLOAD_DIRECTORY.toUri().toString() + "/";
    }
}
