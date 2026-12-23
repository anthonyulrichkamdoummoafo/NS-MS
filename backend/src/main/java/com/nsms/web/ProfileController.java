package com.nsms.web;

import com.nsms.service.ProfileService;
import com.nsms.web.dto.Dtos.ProfileResponse;
import com.nsms.web.dto.Dtos.ProfileUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse get(Authentication auth) {
        return profileService.get(auth.getName());
    }

    @PutMapping
    public ProfileResponse update(Authentication auth, @Valid @RequestBody ProfileUpdateRequest request) {
        return profileService.update(auth.getName(), request);
    }

    @PutMapping("/password")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void password(Authentication auth,
                         @Valid @RequestBody com.nsms.web.dto.Dtos.PasswordChangeRequest request) {
        profileService.changePassword(auth.getName(), request.currentPassword(), request.newPassword());
    }

    @PostMapping("/avatar")
    public ProfileResponse avatar(Authentication auth, @RequestParam("file") MultipartFile file) {
        return profileService.uploadAvatar(auth.getName(), file);
    }
}
