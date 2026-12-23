package com.nsms.web;

import com.nsms.service.NotificationService;
import com.nsms.web.dto.Dtos.NotificationsResponse;
import org.springframework.web.bind.annotation.GetMapping;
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
    public NotificationsResponse list(@RequestParam Long academicYearId) {
        return notificationService.forYear(academicYearId);
    }
}
