package com.is.backend.controllers;

import com.is.backend.domains.entities.QuizEntity;
import com.is.backend.domains.dto.quiz.QuizDTO;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.mappers.QuizMapper;
import com.is.backend.services.QuizService;
import com.is.backend.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
public class QuizController {

    private final QuizService quizService;
    private final UserService userService;
    private final QuizMapper quizMapper;

    public QuizController(QuizService quizService, QuizMapper quizMapper, UserService userService) {
        this.quizService = quizService;
        this.quizMapper = quizMapper;
        this.userService = userService;
    }

    @PostMapping(path = "/creeaza-quiz")
    public QuizDTO createQuestion(@RequestBody @Valid QuizDTO quizDTO, Authentication auth){
        UserEntity author = userService.findByEmail(auth.getName());

        QuizEntity quizEntity = quizMapper.mapFrom(quizDTO);
        quizEntity.setId(null);
        quizEntity.setAuthor(author);
        var saved = quizService.createQuiz(quizEntity);

        return quizMapper.mapTo(saved);
    }

    @GetMapping("/quizzes")
    public List<QuizDTO> myQuizzes(Authentication auth){
        UserEntity author = userService.findByEmail(auth.getName());

        var quizzes = quizService.findByAuthor(author.getId());

        return quizzes.stream()
                .map(quizMapper::mapTo)
                .toList();
    }

    @GetMapping("/quizzes/{id}")
    public QuizDTO getOne(@PathVariable Long id, Authentication auth){
        var author = userService.findByEmail(auth.getName());

        var quiz = quizService.findByIdAndAuthorId(id, author.getId());

        return quizMapper.mapTo(quiz);
    }

    @PutMapping("/quizzes/{id}")
    public QuizDTO updateQuiz(@RequestBody @Valid QuizDTO request, @PathVariable Long id, Authentication auth){
        var user = userService.findByEmail(auth.getName());

        var updated = quizService.updateQuiz(quizMapper.mapFrom(request), id, user.getId());

        return quizMapper.mapTo(updated);
    }

    @DeleteMapping("/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuiz(@PathVariable Long id, Authentication auth){
        var user = userService.findByEmail(auth.getName());

        quizService.deleteQuiz(id, user.getId());
    }
}
