package com.is.backend.services.impl;

import com.is.backend.domains.dto.chat.MessageDTO;
import com.is.backend.domains.dto.chat.SendMessageRequest;
import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.domains.entities.MessageEntity;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.repositories.CompetitionParticipantRepository;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.repositories.MessageRepository;
import com.is.backend.services.ChatService;
import com.is.backend.services.CompetitionService;
import org.hibernate.metamodel.mapping.CollectionPart;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ChatServiceImpl implements ChatService {

    private final MessageRepository messageRepository;
    private final CompetitionRepository competitionRepository;
    private final CompetitionParticipantRepository participantRepository;

    public ChatServiceImpl(MessageRepository messageRepository, CompetitionRepository competitionRepository, CompetitionParticipantRepository participantRepository) {
        this.messageRepository = messageRepository;
        this.competitionRepository = competitionRepository;
        this.participantRepository = participantRepository;
    }


    @Override
    @Transactional
    public MessageDTO sendMessage(Long competitionId, UserEntity user, SendMessageRequest request) {

        CompetitionEntity competition = competitionRepository.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participantRepository.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participants can access chat"));

        if(participant.getTeam() == null){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Participant is not assigned to a team!");
        }

        if(competition.getStatus() == CompetitionStatus.FINISHED){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is finished!");
        }

        MessageEntity message = MessageEntity.builder()
                .team(participant.getTeam())
                .sender(participant.getUser())
                .text(request.getText())
                .sentAt(Instant.now())
                .build();

        messageRepository.save(message);

        return toMessageDTO(message);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageDTO> getMessages(Long competitionId, Long after, UserEntity user) {

        CompetitionEntity competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participantRepository.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participants can access chat"));

        if(participant.getTeam() == null){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Participant is not assigned to a team!");
        }

        if(after != null) return messageRepository.findAllByTeamIdAndIdGreaterThanOrderByIdAsc(
                participant.getTeam().getId(), after).stream()
                .map(e -> toMessageDTO(e))
                .toList();

        var firstMsg = new ArrayList<>(messageRepository
                .findTop50ByTeamIdOrderByIdDesc(participant.getTeam().getId())
                .stream()
                .map(e -> toMessageDTO(e))
                .toList()
        );

        Collections.reverse(firstMsg);

        return firstMsg;
    }

    private MessageDTO toMessageDTO(MessageEntity message){
        return MessageDTO.builder()
                .id(message.getId())
                .senderId(message.getSender().getId())
                .senderName(message.getSender().getName())
                .text(message.getText().trim())
                .sentAt(message.getSentAt())
                .build();
    }
}
