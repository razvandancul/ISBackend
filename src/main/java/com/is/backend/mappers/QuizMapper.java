package com.is.backend.mappers;

import com.is.backend.domains.entities.QuizEntity;
import com.is.backend.domains.dto.quiz.QuizDTO;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

@Component
public class QuizMapper implements Mapper<QuizEntity, QuizDTO>{

    private ModelMapper modelMapper;

    public QuizMapper(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    @Override
    public QuizDTO mapTo(QuizEntity quizEntity) {
        return modelMapper.map(quizEntity, QuizDTO.class);
    }

    @Override
    public QuizEntity mapFrom(QuizDTO quizDTO) {
        return modelMapper.map(quizDTO, QuizEntity.class);
    }
}
