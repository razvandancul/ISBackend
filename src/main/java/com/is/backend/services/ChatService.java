package com.is.backend.services;

import com.is.backend.domains.dto.chat.MessageDTO;
import com.is.backend.domains.dto.chat.SendMessageRequest;
import com.is.backend.domains.entities.UserEntity;

import java.util.List;

public interface ChatService {

    MessageDTO sendMessage(Long competitionId, UserEntity user, SendMessageRequest request);

    List<MessageDTO> getMessages(Long competitionId, Long after, UserEntity user);
}
