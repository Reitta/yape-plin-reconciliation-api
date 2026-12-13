package com.reitta.reconciliation.controller;

import com.reitta.reconciliation.repository.MerchantRepository;
import com.reitta.reconciliation.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final MerchantRepository merchants;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;

    public AuthController(MerchantRepository merchants, PasswordEncoder passwordEncoder, JwtService jwt) {
        this.merchants = merchants;
        this.passwordEncoder = passwordEncoder;
        this.jwt = jwt;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return merchants.findByRucAndActiveTrue(request.ruc())
                .filter(merchant -> request.apiKey().getBytes(StandardCharsets.UTF_8).length <= 72
                        && passwordEncoder.matches(request.apiKey(), merchant.getApiKeyHash()))
                .map(merchant -> ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .body(new LoginResponse(jwt.issueToken(merchant.getRuc()), "Bearer", jwt.expiresInSeconds())))
                .orElseThrow(() -> new BadCredentialsException("RUC o API key inválidos."));
    }

    public record LoginRequest(
            @NotBlank @Pattern(regexp = "[0-9]{11}") String ruc,
            @NotBlank @Size(max = 72) String apiKey) {
    }

    public record LoginResponse(String token, String tokenType, long expiresIn) {
    }
}
