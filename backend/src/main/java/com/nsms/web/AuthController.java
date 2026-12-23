package com.nsms.web;

import com.nsms.domain.AppUser;
import com.nsms.error.ApiException;
import com.nsms.repository.AppUserRepository;
import com.nsms.security.JwtService;
import com.nsms.web.dto.Dtos.LoginRequest;
import com.nsms.web.dto.Dtos.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository userRepository;
    private final JwtService jwtService;

    public AuthController(
            AuthenticationManager authenticationManager,
            AppUserRepository userRepository,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password())
            );
        } catch (AuthenticationException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        AppUser user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        List<String> roles = user.getRoles().stream().map(r -> r.getCode()).toList();
        String token = jwtService.generateToken(user.getUsername(), roles);
        return new LoginResponse(
                token, user.getUsername(), roles,
                user.getTheme(), user.getAvatarPath(), user.getDisplayName());
    }
}
