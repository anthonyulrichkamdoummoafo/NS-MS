package com.nsms.service;

import com.nsms.domain.AppUser;
import com.nsms.error.ApiException;
import com.nsms.repository.AppUserRepository;
import com.nsms.web.dto.Dtos.LastActionResponse;
import com.nsms.web.dto.Dtos.ProfileResponse;
import com.nsms.web.dto.Dtos.ProfileUpdateRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ProfileService {

    private static final Set<String> THEMES = Set.of("forest", "ocean", "sunset", "slate", "rose");
    private static final Set<String> IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp", "image/jpg");

    private final AppUserRepository userRepository;
    private final AuditService auditService;
    private final Path uploadRoot = Path.of(System.getProperty("user.dir"), "uploads", "avatars")
            .toAbsolutePath()
            .normalize();

    private final PasswordEncoder passwordEncoder;

    public ProfileService(AppUserRepository userRepository, AuditService auditService,
                          PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(String username) {
        return toResponse(require(username));
    }

    @Transactional
    public ProfileResponse update(String username, ProfileUpdateRequest request) {
        AppUser user = require(username);
        if (request.displayName() != null) user.setDisplayName(request.displayName().trim());
        if (request.theme() != null) {
            if (!THEMES.contains(request.theme())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown theme. Use: " + THEMES);
            }
            user.setTheme(request.theme());
        }
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public ProfileResponse uploadAvatar(String username, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Avatar file required");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!contentType.isBlank() && !IMAGE_TYPES.contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Avatar must be an image (jpeg, png, gif, webp)");
        }
        try {
            Files.createDirectories(uploadRoot);
            String ext = originalExtension(file.getOriginalFilename(), contentType);
            String filename = username + "-" + UUID.randomUUID() + ext;
            Path target = uploadRoot.resolve(filename).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid avatar path");
            }
            file.transferTo(target);
            AppUser user = require(username);
            user.setAvatarPath("/uploads/avatars/" + filename);
            return toResponse(userRepository.save(user));
        } catch (ApiException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store avatar");
        }
    }

    @Transactional
    public void changePassword(String username, String current, String next) {
        AppUser user = require(username);
        if (!passwordEncoder.matches(current, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(next));
        userRepository.save(user);
    }

    private AppUser require(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private ProfileResponse toResponse(AppUser user) {
        List<String> roles = user.getRoles().stream().map(r -> r.getCode()).toList();
        List<String> permissions = PermissionCatalog.forRoles(roles);
        LastActionResponse lastAction = auditService.lastAction(user.getUsername());
        return new ProfileResponse(
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getTheme(),
                user.getAvatarPath(),
                roles,
                permissions,
                lastAction
        );
    }

    private static String originalExtension(String name, String contentType) {
        if (name != null && name.contains(".")) {
            String ext = name.substring(name.lastIndexOf('.')).toLowerCase(Locale.ROOT);
            if (ext.matches("\\.(jpe?g|png|gif|webp)")) return ext;
        }
        return switch (contentType) {
            case "image/jpeg", "image/jpg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> ".png";
        };
    }
}
