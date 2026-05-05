package com.infosys.vms.controller;

import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.NotificationResponseDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.service.NotificationService;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final SecurityUtil securityUtil;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<NotificationResponseDTO>>> getMine(
            @RequestParam(required = false) Boolean isRead, Pageable pageable) {
        User actor = securityUtil.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(
                notificationService.getNotifications(actor.getId(), isRead, pageable)));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(@PathVariable Long id) {
        User actor = securityUtil.getCurrentUser();
        notificationService.markAsRead(id, actor.getId());
        return ResponseEntity.ok(ApiResponse.ok("Marked as read"));
    }

    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllRead() {
        User actor = securityUtil.getCurrentUser();
        notificationService.markAllAsRead(actor.getId());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read"));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Long>> unreadCount() {
        User actor = securityUtil.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(notificationService.getUnreadCount(actor.getId())));
    }
}
