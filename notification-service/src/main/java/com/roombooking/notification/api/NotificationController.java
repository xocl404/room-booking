package com.roombooking.notification.api;

import com.roombooking.notification.api.dto.NotificationResponse;
import com.roombooking.notification.domain.NotificationStatus;
import com.roombooking.notification.service.NotificationService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationResponse> findAll(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-User-Roles") String userRoles,
            @RequestParam(required = false) NotificationStatus status) {
        return notificationService.findAll(CurrentUserRoles.parse(userRoles).isAdmin(), status);
    }
}
