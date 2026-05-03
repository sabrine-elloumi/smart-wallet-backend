package com.excellia.wallet.dto;

import com.excellia.wallet.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {

    private String id;
    private String phoneNumber;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private Boolean active;
    private String preferredCurrency;
    private String preferredLanguage;
    private Boolean darkMode;
    private LocalDateTime createdAt;

    public static UserDto fromEntity(User user) {
        return UserDto.builder()
                .id(user.getId().toString())
                .phoneNumber(user.getPhoneNumber())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(user.getRole())
                .active(user.getActive())
                .preferredCurrency(user.getPreferredCurrency())
                .preferredLanguage(user.getPreferredLanguage())
                .darkMode(user.getDarkMode())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
