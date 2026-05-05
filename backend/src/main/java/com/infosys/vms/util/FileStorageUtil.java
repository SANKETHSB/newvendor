package com.infosys.vms.util;

import com.infosys.vms.exception.BusinessRuleViolationException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Component
@Slf4j
public class FileStorageUtil {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private static final long MAX_SIZE = 10L * 1024 * 1024;

    @Value("${file.upload-dir}")
    private String uploadDir;

    public String storeFile(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleViolationException("File is empty");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessRuleViolationException("File size exceeds 10 MB limit");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BusinessRuleViolationException("Only PDF and DOC files are allowed");
        }
        try {
            Path target = Paths.get(uploadDir, subDir).toAbsolutePath().normalize();
            Files.createDirectories(target);

            String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
            String safeName = UUID.randomUUID() + "_" + original.replaceAll("\\s+", "_");
            Path filePath = target.resolve(safeName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            return filePath.toString();
        } catch (IOException ex) {
            log.error("Failed to store file", ex);
            throw new BusinessRuleViolationException("Failed to store file: " + ex.getMessage());
        }
    }

    public byte[] readFile(String filePath) {
        try {
            return Files.readAllBytes(Paths.get(filePath));
        } catch (IOException ex) {
            throw new BusinessRuleViolationException("Failed to read file: " + ex.getMessage());
        }
    }

    public String getClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader != null && !xfHeader.isBlank()) {
            return xfHeader.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
