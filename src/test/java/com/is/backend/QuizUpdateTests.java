package com.is.backend;

import com.is.backend.domains.entities.*;
import com.is.backend.repositories.*;
import com.is.backend.services.QuizService;
import com.is.backend.services.impl.QuizServiceImpl;
import jakarta.persistence.EntityManagerFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(QuizUpdateTests.Config.class)
class QuizUpdateTests {
    @Configuration
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = QuizRepository.class)
    @Import(QuizServiceImpl.class)
    static class Config {
        @Bean
        DataSource dataSource() {
            var dataSource = new JdbcDataSource();
            dataSource.setURL("jdbc:h2:mem:quiz-update;DB_CLOSE_DELAY=-1");
            return dataSource;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setPackagesToScan("com.is.backend.domains.entities");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return factory;
        }

        @Bean
        PlatformTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }
    }

    @Autowired QuizService service;
    @Autowired QuizRepository quizzes;
    @Autowired QuestionRepository questions;
    @Autowired VariantRepository variants;
    @Autowired UserRepository users;
    @Autowired PlatformTransactionManager transactionManager;
    TransactionTemplate tx;
    QuizEntity original;
    UserEntity author;
    String prefix;

    @BeforeEach
    void seed() {
        tx = new TransactionTemplate(transactionManager);
        prefix = UUID.randomUUID().toString();
        tx.executeWithoutResult(status -> {
            author = users.save(UserEntity.builder()
                    .name("Creator").email(prefix + "@example.com")
                    .password("unused").role(UserRole.CREATOR).build());
            original = quizzes.save(QuizEntity.builder().name("Original").capacity(4)
                    .author(author)
                    .questions(new ArrayList<>(List.of(question("q1"), question("q2"), question("q3"))))
                    .build());
        });
    }

    private VariantEntity variant(String id, boolean correct) {
        return VariantEntity.builder().id(prefix + id).text(id).correct(correct).build();
    }

    private QuestionEntity question(String id) {
        return QuestionEntity.builder().id(prefix + id).text(id)
                .variants(new ArrayList<>(List.of(
                        variant(id + "a", true), variant(id + "b", false))))
                .build();
    }

    private QuizEntity request(QuestionEntity... questions) {
        return QuizEntity.builder().name("Updated").capacity(6)
                .questions(new ArrayList<>(Arrays.asList(questions))).build();
    }

    private void assertUnchanged() {
        tx.executeWithoutResult(status -> {
            var reloaded = quizzes.findById(original.getId()).orElseThrow();
            assertEquals("Original", reloaded.getName());
            assertEquals(List.of(prefix + "q1", prefix + "q2", prefix + "q3"),
                    reloaded.getQuestions().stream().map(QuestionEntity::getId).toList());
            assertEquals("q1", reloaded.getQuestions().get(0).getText());
            assertEquals(2, reloaded.getQuestions().get(0).getVariants().size());
        });
    }

    @Test
    void updatesAddsDeletesAndReordersAcrossCommittedTransactions() {
        var q1 = question("q1");
        q1.setText("Edited question");
        q1.setVariants(new ArrayList<>(List.of(variant("q1c", false), variant("q1a", true))));
        q1.getVariants().get(1).setText("Edited answer");

        var request = request(question("q3"), q1, question("q4"));
        // Forged body identifiers must not change the target or ownership.
        request.setId(-123L);
        request.setAuthor(UserEntity.builder().id(-456L).build());
        service.updateQuiz(request, original.getId(), author.getId());

        tx.executeWithoutResult(status -> {
            var reloaded = quizzes.findById(original.getId()).orElseThrow();
            assertEquals("Updated", reloaded.getName());
            assertEquals(6, reloaded.getCapacity());
            assertEquals(author.getId(), reloaded.getAuthor().getId());
            assertEquals(List.of(prefix + "q3", prefix + "q1", prefix + "q4"),
                    reloaded.getQuestions().stream().map(QuestionEntity::getId).toList());
            var edited = reloaded.getQuestions().get(1);
            assertEquals("Edited question", edited.getText());
            assertEquals(List.of(prefix + "q1c", prefix + "q1a"),
                    edited.getVariants().stream().map(VariantEntity::getId).toList());
            assertEquals("Edited answer", edited.getVariants().get(1).getText());
            assertTrue(edited.getVariants().get(1).getCorrect());
            assertFalse(questions.existsById(prefix + "q2"));
            assertFalse(variants.existsById(prefix + "q2a"));
            assertFalse(variants.existsById(prefix + "q2b"));
            assertFalse(variants.existsById(prefix + "q1b"));
            assertTrue(variants.existsById(prefix + "q4a"));
        });

        // A second update exercises the same lists after a fresh load.
        service.updateQuiz(request(question("q1"), question("q3")),
                original.getId(), author.getId());
        assertFalse(questions.existsById(prefix + "q4"));
        assertFalse(variants.existsById(prefix + "q4a"));
    }

    @Test
    void otherAuthorAndMissingQuizReturn404WithoutChanges() {
        for (Long quizId : List.of(original.getId(), -1L)) {
            var error = assertThrows(ResponseStatusException.class,
                    () -> service.updateQuiz(request(question("q1")), quizId, -1L));
            assertEquals(404, error.getStatusCode().value());
        }
        assertUnchanged();
    }

    @Test
    void rejectsQuestionFromAnotherQuiz() {
        tx.executeWithoutResult(status -> quizzes.save(QuizEntity.builder()
                .name("Other").capacity(2).author(author)
                .questions(new ArrayList<>(List.of(question("foreign")))).build()));
        var error = assertThrows(ResponseStatusException.class, () ->
                service.updateQuiz(request(question("q1"), question("foreign")),
                        original.getId(), author.getId()));
        assertEquals(400, error.getStatusCode().value());
        assertUnchanged();
    }

    @Test
    void rejectsVariantFromAnotherQuestionEvenIfSourceIsRemoved() {
        var q1 = question("q1");
        q1.setVariants(new ArrayList<>(List.of(
                variant("q1a", true), variant("q2b", false))));
        var error = assertThrows(ResponseStatusException.class, () ->
                service.updateQuiz(request(q1), original.getId(), author.getId()));
        assertEquals(400, error.getStatusCode().value());
        assertUnchanged();
    }

    @Test
    void rejectsDuplicateQuestionAndVariantIds() {
        assertThrows(ResponseStatusException.class, () ->
                service.updateQuiz(request(question("q1"), question("q1")),
                        original.getId(), author.getId()));
        var q4 = question("q4");
        var q5 = question("q5");
        q5.getVariants().get(0).setId(q4.getVariants().get(0).getId());
        assertThrows(ResponseStatusException.class, () ->
                service.updateQuiz(request(q4, q5), original.getId(), author.getId()));
        assertUnchanged();
        assertFalse(questions.existsById(prefix + "q4"));
    }

    @Test
    void rejectsInvalidAnswerCountBeforeApplyingEarlierChanges() {
        var q1 = question("q1");
        q1.setText("Should not be saved");
        var q2 = question("q2");
        q2.getVariants().get(1).setCorrect(true);
        var error = assertThrows(ResponseStatusException.class, () ->
                service.updateQuiz(request(q1, q2), original.getId(), author.getId()));
        assertEquals(400, error.getStatusCode().value());
        assertUnchanged();
    }

    @Test
    void rejectsEmptyQuestionList() {
        var error = assertThrows(ResponseStatusException.class, () ->
                service.updateQuiz(request(), original.getId(), author.getId()));
        assertEquals(400, error.getStatusCode().value());
        assertUnchanged();
    }
}
