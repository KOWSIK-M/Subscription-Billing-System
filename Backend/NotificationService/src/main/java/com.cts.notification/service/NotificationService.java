package com.cts.notification.service;

import com.cts.notification.dto.request.NotificationRequestDTO;
import com.cts.notification.dto.response.NotificationResponseDTO;
import com.cts.notification.exception.TemplateNotFoundException;
import com.cts.notification.model.Notification;
import com.cts.notification.model.NotificationStatus;
import com.cts.notification.model.Template;
import com.cts.notification.repository.NotificationRepository;
import com.cts.notification.repository.TemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final TemplateRepository templateRepository;
    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    @Value("${notification.retry.max-attempts}")
    private int maxRetryAttempts;

    public NotificationResponseDTO sendNotification(NotificationRequestDTO request) {

        // 1. Fetch template
        Template template = templateRepository.findByName(request.getTemplateName())
                .orElseThrow(() ->
                        new TemplateNotFoundException(
                                "Template not found: " + request.getTemplateName()));

        // 2. Fill placeholders
        String subject = fillPlaceholders(template.getSubject(), request.getPlaceholders());
        String body = fillPlaceholders(template.getBody(), request.getPlaceholders());

        // 3. Save initial notification record (PENDING)
        Notification notification = Notification.builder()
                .recipientEmail(request.getRecipientEmail())
                .templateName(request.getTemplateName())
                .subject(subject)
                .body(body)
                .status(NotificationStatus.PENDING)
                .retryCount(0)
                .createdAt(LocalDateTime.now())
                .build();

        notification = notificationRepository.save(notification);

        // 4. Retry logic for email sending
        int attempts = 0;

        while (attempts < maxRetryAttempts) {
            try {
                emailService.sendEmail(
                        request.getRecipientEmail(), subject, body);

                notification.setStatus(NotificationStatus.SENT);
                notification.setSentAt(LocalDateTime.now());
                notificationRepository.save(notification);

                log.info("Notification sent successfully to {}", request.getRecipientEmail());

                return NotificationResponseDTO.builder()
                        .notificationId(notification.getId())
                        .status("SENT")
                        .message("Notification sent successfully")
                        .build();

            } catch (Exception e) {
                attempts++;
                notification.setRetryCount(attempts);
                notification.setErrorMessage(e.getMessage());
                notificationRepository.save(notification);
                log.warn("Email attempt {} failed: {}", attempts, e.getMessage());
            }
        }

        // 5. All retries failed
        notification.setStatus(NotificationStatus.FAILED);
        notificationRepository.save(notification);

        log.error("Notification FAILED after {} attempts for {}",
                maxRetryAttempts, request.getRecipientEmail());

        return NotificationResponseDTO.builder()
                .notificationId(notification.getId())
                .status("FAILED")
                .message("Notification failed after " + maxRetryAttempts + " attempts")
                .build();
    }

    /**
     * Resend a previously FAILED (or PENDING) notification using its stored subject + body.
     * Resets retryCount and tries up to maxRetryAttempts times.
     */
    public NotificationResponseDTO resendNotification(Notification notification) {
        notification.setRetryCount(0);
        notification.setErrorMessage(null);
        notification.setStatus(NotificationStatus.PENDING);
        notificationRepository.save(notification);

        int attempts = 0;
        while (attempts < maxRetryAttempts) {
            try {
                emailService.sendEmail(
                        notification.getRecipientEmail(),
                        notification.getSubject(),
                        notification.getBody());
                notification.setStatus(NotificationStatus.SENT);
                notification.setSentAt(LocalDateTime.now());
                notificationRepository.save(notification);
                log.info("Resend successful for notification {} to {}",
                        notification.getId(), notification.getRecipientEmail());
                return NotificationResponseDTO.builder()
                        .notificationId(notification.getId())
                        .status("SENT")
                        .message("Notification resent successfully")
                        .build();
            } catch (Exception e) {
                attempts++;
                notification.setRetryCount(attempts);
                notification.setErrorMessage(e.getMessage());
                log.warn("Resend attempt {} failed for notification {}: {}",
                        attempts, notification.getId(), e.getMessage());
            }
        }

        notification.setStatus(NotificationStatus.FAILED);
        notificationRepository.save(notification);
        log.error("Resend FAILED after {} attempts for notification {}",
                maxRetryAttempts, notification.getId());
        return NotificationResponseDTO.builder()
                .notificationId(notification.getId())
                .status("FAILED")
                .message("Resend failed after " + maxRetryAttempts + " attempts")
                .build();
    }

    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }

    // Helper method to replace placeholders like {{key}}
    private String fillPlaceholders(String text, Map<String, String> placeholders) {
        if (placeholders == null || placeholders.isEmpty()) {
            return text;
        }
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            text = text.replace(
                    "{{" + entry.getKey() + "}}", entry.getValue());
        }
        return text;
    }
}