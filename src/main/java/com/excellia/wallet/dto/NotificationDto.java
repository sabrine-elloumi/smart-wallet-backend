package com.excellia.wallet.dto;

import com.excellia.wallet.entity.Notification;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private String id;
    private String type;
    private String title;
    private String body;
    private Boolean isRead;
    private LocalDateTime sentAt;
    private LocalDateTime readAt;

    public static NotificationDto fromEntity(Notification n) {
        return NotificationDto.builder()
                .id(n.getId().toString())
                .type(n.getType())
                .title(n.getTitle())
                .body(n.getBody())
                .isRead(n.getIsRead())
                .sentAt(n.getSentAt())
                .readAt(n.getReadAt())
                .build();
    }
}
