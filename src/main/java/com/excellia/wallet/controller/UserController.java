package com.excellia.wallet.controller;

import com.excellia.wallet.dto.ChangePasswordRequest;
import com.excellia.wallet.dto.UpdateProfileRequest;
import com.excellia.wallet.dto.UserDto;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Gestion du profil utilisateur")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté")
    public ResponseEntity<UserDto> getMe(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }

    @PutMapping("/me")
    @Operation(summary = "Modifier son profil")
    public ResponseEntity<UserDto> updateMe(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateProfileRequest request) {
        User updated = userService.updateProfile(user, request);
        return ResponseEntity.ok(UserDto.fromEntity(updated));
    }

    @PutMapping("/me/password")
    @Operation(summary = "Changer son mot de passe")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user, request);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Mot de passe modifié avec succès");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/me")
    @Operation(summary = "Supprimer son compte (RGPD)")
    public ResponseEntity<Map<String, String>> deleteMe(@AuthenticationPrincipal User user) {
        userService.deleteAccount(user);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Compte supprimé avec succès");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me/export")
    @Operation(summary = "Exporter ses données (RGPD)")
    public ResponseEntity<UserDto> exportMe(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }
}
