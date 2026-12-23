package com.nsms.service;

import com.nsms.domain.UserAuditLog;
import com.nsms.repository.UserAuditLogRepository;
import com.nsms.web.dto.Dtos.LastActionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final UserAuditLogRepository repository;

    public AuditService(UserAuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String username, String method, String path) {
        if (username == null || username.isBlank()) return;
        if (path == null || !path.startsWith("/api/")) return;
        if (path.startsWith("/api/auth") || path.startsWith("/api/notifications") || path.startsWith("/api/profile/last-action")) {
            return;
        }
        String summary = summarize(method, path);
        if (summary == null) return;
        UserAuditLog log = new UserAuditLog();
        log.setUsername(username);
        log.setAction(method + " " + simplifyPath(path));
        log.setSummary(summary);
        log.setHttpMethod(method);
        log.setPath(path.length() > 255 ? path.substring(0, 255) : path);
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public LastActionResponse lastAction(String username) {
        return repository.findFirstByUsernameOrderByCreatedAtDesc(username)
                .map(a -> new LastActionResponse(a.getSummary(), a.getCreatedAt()))
                .orElse(null);
    }

    private static String simplifyPath(String path) {
        String cleaned = path.split("\\?")[0];
        return cleaned.length() > 64 ? cleaned.substring(0, 64) : cleaned;
    }

    private static String summarize(String method, String path) {
        String p = path.split("\\?")[0];
        return switch (method) {
            case "POST" -> {
                if (p.contains("/payments")) yield "Recorded a payment";
                if (p.contains("/charges")) yield "Added a fee charge";
                if (p.contains("/students")) yield "Created a student";
                if (p.contains("/parents")) yield "Created a parent";
                if (p.contains("/teachers")) yield "Created a teacher";
                if (p.contains("/classes") && p.contains("/subjects")) yield "Assigned a subject to a class";
                if (p.matches(".*/classes/?$") || p.endsWith("/classes")) yield "Created a class";
                if (p.contains("/subjects")) yield "Created a subject";
                if (p.contains("/academic-years")) yield "Created an academic year";
                if (p.contains("/avatar")) yield "Changed profile picture";
                if (p.contains("/import")) yield "Imported Excel data";
                if (p.contains("/notify-payment")) yield "Emailed payment summary";
                yield "Created a record";
            }
            case "PUT", "PATCH" -> {
                if (p.contains("/profile")) yield "Updated profile / theme";
                if (p.contains("/class-fee") || p.contains("/structures")) yield "Set class school fees";
                if (p.contains("/students")) yield "Updated a student";
                if (p.contains("/parents")) yield "Updated a parent";
                if (p.contains("/teachers")) yield "Updated a teacher";
                if (p.contains("/classes") && p.contains("/subjects")) yield "Updated a class coefficient";
                if (p.contains("/classes")) yield "Updated a class";
                if (p.contains("/subjects")) yield "Updated a subject";
                if (p.contains("/academic-years")) yield "Updated an academic year";
                yield "Updated a record";
            }
            case "DELETE" -> {
                if (p.contains("/subjects")) yield "Removed / deactivated a subject";
                if (p.contains("/students")) yield "Deleted a student";
                yield "Removed a record";
            }
            default -> null;
        };
    }
}
