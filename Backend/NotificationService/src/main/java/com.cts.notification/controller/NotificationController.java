package com.cts.notification.controller;

import com.cts.notification.dto.request.NotificationRequestDTO;
import com.cts.notification.dto.response.NotificationResponseDTO;
import com.cts.notification.exception.TemplateNotFoundException;
import com.cts.notification.model.Notification;
import com.cts.notification.model.Template;
import com.cts.notification.repository.TemplateRepository;
import com.cts.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Slf4j
@RestController
@RequestMapping
@RequiredArgsConstructor
@Tag(name = "Notification", description = "Notification Service API")
public class NotificationController {

    private final NotificationService notificationService;
    private final TemplateRepository templateRepository;


    @Operation(summary = "Send a notification email using a template")
    @ApiResponse(responseCode = "200", description = "Notification sent or failed with details")
    @ApiResponse(responseCode = "401", description = "Unauthorized - missing or invalid JWT")
    @ApiResponse(responseCode = "404", description = "Template not found")
    /**
     * POST /notifications/send
     * Called by other services (Billing, Auth) via Feign (no gateway headers — allow) OR
     * called through Gateway by ADMIN.
     */
    @PostMapping("/notifications/send")
    public ResponseEntity<NotificationResponseDTO> sendNotification(
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @Valid @RequestBody NotificationRequestDTO request
    ) {
        // If called via Gateway, enforce ADMIN role
        if (roles != null) {
            List<String> roleList = Arrays.asList(roles.split(","));
            if (!roleList.contains("ADMIN")) {
                return ResponseEntity.status(403).build();
            }
        }
        log.info("POST /notifications/send to: {}", request.getRecipientEmail());
        return ResponseEntity.ok(notificationService.sendNotification(request));
    }


    /**
     * GET /notifications
     * ADMIN only — view all notification delivery records.
     */
    @GetMapping("/notifications")
    public ResponseEntity<List<Notification>> getAllNotifications(
            @RequestHeader("X-User-Roles") String roles) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("ADMIN")) {
            return ResponseEntity.status(403).build();
        }
        log.info("GET /notifications (admin)");
        return ResponseEntity.ok(notificationService.getAllNotifications());
    }

    /**
     * GET /templates
     * ADMIN only — view all email templates.
     */
    @GetMapping("/templates")
    public ResponseEntity<List<Template>> getAllTemplates(
            @RequestHeader("X-User-Roles") String roles) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("ADMIN")) {
            return ResponseEntity.status(403).build();
        }
        log.info("GET /templates (admin)");
        return ResponseEntity.ok(templateRepository.findAll());
    }

    /**
     * GET /templates/{id}
     * ADMIN only.
     */
    @GetMapping("/templates/{id}")
    public ResponseEntity<Template> getTemplateById(
            @RequestHeader("X-User-Roles") String roles,
            @PathVariable Long id) {
        List<String> roleList = Arrays.asList(roles.split(","));
        if (!roleList.contains("ADMIN")) {
            return ResponseEntity.status(403).build();
        }
        log.info("GET /templates/{} (admin)", id);
        return ResponseEntity.ok(
                templateRepository.findById(id)
                        .orElseThrow(() ->
                                new TemplateNotFoundException(
                                        "Template not found with id: " + id))
        );
    }
}
