
package edu.w04ist.si041g.backend.auth;

import edu.w04ist.si041g.backend.auth.dto.LoginRequest;
import edu.w04ist.si041g.backend.auth.dto.LoginResponse;
import edu.w04ist.si041g.backend.auth.dto.RefreshTokenRequest;
import edu.w04ist.si041g.backend.auth.email.AuthVerificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final AuthVerificationService verificationService;

    public AuthController(
            AuthService authService,
            AuthVerificationService verificationService
    ) {
        this.authService = authService;
        this.verificationService = verificationService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        try {
            return ResponseEntity.ok(authService.login(loginRequest));
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode().value() == 403
                    && "User account is inactive".equals(exception.getReason())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                        Map.of(
                                "code", "ACCOUNT_BANNED",
                                "message", "Your account has been banned."
                        )
                );
            }

            throw exception;
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @RequestBody RefreshTokenRequest refreshTokenRequest
    ) {
        return ResponseEntity.ok(
                authService.refresh(refreshTokenRequest.getRefreshToken())
        );
    }

    @GetMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(
            @RequestParam("token") String token
    ) {
        String message = verificationService.verifyEmail(token);
        return ResponseEntity.ok(message);
    }

    @GetMapping("/reset-password/{email}")
    public ResponseEntity<Void> resetPassword(
            @PathVariable("email") String email
    ) {
        verificationService.sendResetPasswordMail(email);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/reset-password/confirm")
    public ResponseEntity<String> confirmResetPassword(
            @RequestParam("token") String token
    ) {
        String message =
                verificationService.verifyResetPasswordToken(token);
        return ResponseEntity.ok(message);
    }
}
