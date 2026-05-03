package com.excellia.wallet.controller;

import com.excellia.wallet.dto.LoginRequest;
import com.excellia.wallet.dto.LoginResponse;
import com.excellia.wallet.dto.RegisterRequest;
import com.excellia.wallet.dto.UserDto;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.exception.BusinessException;
import com.excellia.wallet.security.JwtUtil;
import com.excellia.wallet.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Endpoints d'authentification")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    @PostMapping("/register")
    @Operation(summary = "Inscription d'un nouvel utilisateur")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterRequest request) {
        User user = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserDto.fromEntity(user));
    }

    @PostMapping("/login")
    @Operation(summary = "Connexion et récupération d'un token JWT")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        User user = userService.findByPhoneNumber(request.getPhoneNumber());

        if (!user.getActive()) {
            throw new BusinessException("Ce compte est désactivé");
        }

        if (!userService.checkPassword(user, request.getPassword())) {
            throw new BadCredentialsException("Mot de passe incorrect");
        }

        String token = jwtUtil.generateToken(
                user.getPhoneNumber(),
                user.getId().toString(),
                user.getRole()
        );

        LoginResponse response = LoginResponse.builder()
                .token(token)
                .userId(user.getId().toString())
                .phoneNumber(user.getPhoneNumber())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .expiresIn(jwtExpiration / 1000)
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté")
    public ResponseEntity<UserDto> getCurrentUser(
            @org.springframework.security.core.annotation.AuthenticationPrincipal User user) {
        if (user == null) {
            throw new BusinessException("Non authentifié");
        }
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }
}
