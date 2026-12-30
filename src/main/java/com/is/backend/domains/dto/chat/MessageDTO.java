package com.is.backend.domains.dto.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class MessageDTO {

    private Long id;
    private Long senderId;
    private String senderName;
    private String text;
    private Instant sentAt;
}
