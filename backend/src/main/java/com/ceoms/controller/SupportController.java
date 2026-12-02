package com.ceoms.controller;

import com.ceoms.dto.response.ApiResponse;
import com.ceoms.dto.response.PageResponse;
import com.ceoms.entity.Announcement;
import com.ceoms.entity.AuditLog;
import com.ceoms.entity.Notification;
import com.ceoms.exception.ForbiddenException;
import com.ceoms.exception.ResourceNotFoundException;
import com.ceoms.repository.AnnouncementRepository;
import com.ceoms.repository.AuditLogRepository;
import com.ceoms.repository.NotificationRepository;
import com.ceoms.security.SecurityUtils;
import com.ceoms.util.PageUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Support")
public class SupportController {

    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AnnouncementRepository announcementRepository;
    private final SecurityUtils securityUtils;

    @GetMapping("/notifications")
    @Transactional(readOnly = true)
    public ApiResponse<PageResponse<Map<String, Object>>> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Map<String, Object>> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                securityUtils.getCurrentUserId(), PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100)))
                .map(this::toNotificationMap);
        return ApiResponse.success(PageUtil.toPageResponse(result));
    }

    @PutMapping("/notifications/{id}/read")
    @Transactional
    public ApiResponse<Void> markRead(@PathVariable Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getUser().getId().equals(securityUtils.getCurrentUserId())) {
            throw new ForbiddenException("Cannot modify another user's notification");
        }
        n.setRead(true);
        notificationRepository.save(n);
        return ApiResponse.success(null);
    }

    @PutMapping("/notifications/read-all")
    @Transactional
    public ApiResponse<Void> markAllRead() {
        notificationRepository.findByUserIdOrderByCreatedAtDesc(
                securityUtils.getCurrentUserId(), PageRequest.of(0, 1000))
                .forEach(n -> { n.setRead(true); notificationRepository.save(n); });
        return ApiResponse.success(null);
    }

    @GetMapping("/audit")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public ApiResponse<PageResponse<Map<String, Object>>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Map<String, Object>> result = auditLogRepository.findAll(
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by("timestamp").descending()))
                .map(this::toAuditMap);
        return ApiResponse.success(PageUtil.toPageResponse(result));
    }

    @GetMapping("/announcements")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> getAnnouncements() {
        return ApiResponse.success(announcementRepository.findByActiveTrueOrderByCreatedAtDesc().stream()
                .map(this::toAnnouncementMap).toList());
    }

    private Map<String, Object> toNotificationMap(Notification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("type", n.getType());
        m.put("referenceId", n.getReferenceId());
        m.put("read", n.getRead());
        m.put("createdAt", n.getCreatedAt());
        return m;
    }

    private Map<String, Object> toAuditMap(AuditLog a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("userEmail", a.getUser() != null ? a.getUser().getEmail() : "system");
        m.put("action", a.getAction());
        m.put("entityType", a.getEntityType());
        m.put("entityId", a.getEntityId());
        m.put("oldValue", a.getOldValue());
        m.put("newValue", a.getNewValue());
        m.put("ipAddress", a.getIpAddress());
        m.put("timestamp", a.getTimestamp());
        return m;
    }

    private Map<String, Object> toAnnouncementMap(Announcement a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("content", a.getContent());
        m.put("active", a.getActive());
        m.put("createdAt", a.getCreatedAt());
        return m;
    }
}
