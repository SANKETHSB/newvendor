package com.infosys.vms.controller;

import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * Controller for cleaning up test data during development.
 * REMOVE THIS IN PRODUCTION!
 */
@RestController
@RequestMapping("/api/test")
@RequiredArgsConstructor
@Slf4j
public class TestDataController {

    private final VendorRepository vendorRepository;
    private final UserRepository userRepository;
    private final PendingVendorRegistrationRepository pendingVendorRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;

    @DeleteMapping("/cleanup-vendor/{email}")
    @Transactional
    public ResponseEntity<ApiResponse<String>> cleanupVendor(@PathVariable String email) {
        log.info("Cleaning up test data for email: {}", email);
        
        int vendorCount = 0;
        int userCount = 0;
        int pendingCount = 0;
        int notificationCount = 0;
        
        // Find user first
        var userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            Long userId = userOpt.get().getId();
            
            // Delete notifications for this user
            var notifications = notificationRepository.findAll().stream()
                    .filter(n -> n.getUser().getId().equals(userId))
                    .toList();
            notificationCount = notifications.size();
            notificationRepository.deleteAll(notifications);
            
            // Delete vendor
            var vendors = vendorRepository.findAll().stream()
                    .filter(v -> v.getContactEmail().equals(email))
                    .toList();
            for (var v : vendors) {
                vendorRepository.delete(v);
                vendorCount++;
            }
            
            // Delete user
            userRepository.delete(userOpt.get());
            userCount++;
        }
        
        // Delete pending registration
        var pendingOpt = pendingVendorRepository.findByEmail(email);
        if (pendingOpt.isPresent()) {
            pendingVendorRepository.delete(pendingOpt.get());
            pendingCount++;
        }
        
        String message = String.format("Cleaned up: %d vendors, %d users, %d notifications, %d pending registrations for %s", 
                vendorCount, userCount, notificationCount, pendingCount, email);
        log.info(message);
        
        return ResponseEntity.ok(ApiResponse.success(message));
    }

    @DeleteMapping("/cleanup-all-vendors")
    @Transactional
    public ResponseEntity<ApiResponse<String>> cleanupAllVendors() {
        log.info("Cleaning up ALL vendor test data");
        
        int vendorCount = 0;
        int userCount = 0;
        int pendingCount = 0;
        int notificationCount = 0;
        
        // Get all vendor users first
        var vendorUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole().name().equals("VENDOR"))
                .toList();
        
        for (var user : vendorUsers) {
            // Delete notifications for this user
            var notifications = notificationRepository.findAll().stream()
                    .filter(n -> n.getUser().getId().equals(user.getId()))
                    .toList();
            notificationCount += notifications.size();
            notificationRepository.deleteAll(notifications);
        }
        
        // Delete all vendors (this will cascade delete compliance documents)
        var allVendors = vendorRepository.findAll();
        for (var v : allVendors) {
            vendorRepository.delete(v);
            vendorCount++;
        }
        
        // Delete all vendor users
        for (var u : vendorUsers) {
            userRepository.delete(u);
            userCount++;
        }
        
        // Delete all pending registrations
        var allPending = pendingVendorRepository.findAll();
        for (var p : allPending) {
            pendingVendorRepository.delete(p);
            pendingCount++;
        }
        
        String message = String.format("Cleaned up ALL: %d vendors, %d users, %d notifications, %d pending registrations", 
                vendorCount, userCount, notificationCount, pendingCount);
        log.info(message);
        
        return ResponseEntity.ok(ApiResponse.success(message));
    }
}
