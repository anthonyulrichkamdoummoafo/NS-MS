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
    public NotificationsResponse list(@RequestParam Long academicYearId,
                                      org.springframework.security.core.Authentication auth) {
        boolean money = auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_ACCOUNTANT"));
        return notificationService.forYear(academicYearId, auth.getName(), money);
    }

    @org.springframework.web.bind.annotation.PostMapping("/read")
    public void read(@org.springframework.web.bind.annotation.RequestBody java.util.List<String> keys,
                     org.springframework.security.core.Authentication auth) {
        notificationService.markRead(auth.getName(), keys);
    }
}
