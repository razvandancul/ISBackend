package com.is.backend.controllers;

import com.is.backend.domains.dto.chat.MessageDTO;
import com.is.backend.domains.dto.chat.SendMessageRequest;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.services.ChatService;
import com.is.backend.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ChatController {
    private final UserService userService;
    private final ChatService chatService;

    public ChatController(UserService userService, ChatService chatService) {
        this.userService = userService;
        this.chatService = chatService;
    }

    @GetMapping("/competitions/{id}/messages")
    public ResponseEntity<List<MessageDTO>> getMessages(@RequestParam(required = false) Long after,
                                        @PathVariable Long id,
                                        Authentication auth){
        UserEntity user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(chatService.getMessages(id, after, user));
    }

    @PostMapping("/competitions/{id}/messages")
    public ResponseEntity<MessageDTO> sendMessage(@Valid @RequestBody SendMessageRequest request,
                                                  @PathVariable Long id,
                                                  Authentication auth){
        UserEntity user = userService.findByEmail(auth.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatService.sendMessage(id, user, request));
    }
}
