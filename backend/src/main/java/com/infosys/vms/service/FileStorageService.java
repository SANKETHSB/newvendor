package com.infosys.vms.service;

import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.util.FileStorageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final FileStorageUtil fileStorageUtil;

    public String storeRFQAttachment(Long rfqId, MultipartFile file) {
        return fileStorageUtil.storeFile(file, "rfq-attachments/" + rfqId);
    }

    public String storeQuotationDocument(Long quotationId, MultipartFile file) {
        return fileStorageUtil.storeFile(file, "quotation-documents/" + quotationId);
    }

    public RFQService.AttachmentDownloadResult loadFile(String filePath) {
        try {
            Path path = Paths.get(filePath).normalize();
            Resource resource = new UrlResource(path.toUri());
            
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("File not found or not readable", "path", filePath);
            }
            
            String filename = path.getFileName().toString();
            // Remove UUID prefix if present
            if (filename.contains("_")) {
                filename = filename.substring(filename.indexOf("_") + 1);
            }
            
            return new RFQService.AttachmentDownloadResult(resource, filename);
        } catch (IOException ex) {
            throw new BusinessRuleViolationException("Failed to load file: " + ex.getMessage());
        }
    }

    public void deleteFile(String filePath) {
        try {
            Path path = Paths.get(filePath).normalize();
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            // Log but don't throw - deletion failure shouldn't block operations
            System.err.println("Failed to delete file: " + filePath + " - " + ex.getMessage());
        }
    }
}
