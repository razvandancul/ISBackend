package com.is.backend;

import com.is.backend.domains.dto.competition.CreateCompetitionRequest;
import com.is.backend.domains.entities.*;
import com.is.backend.repositories.*;
import com.is.backend.services.CompetitionParticipantService;
import com.is.backend.services.CompetitionService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:competition-lobby",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CompetitionLobbyTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired UserRepository users;
    @Autowired QuizRepository quizzes;
    @Autowired CompetitionRepository competitions;
    @Autowired CompetitionParticipantRepository participants;
    @Autowired CompetitionService competitionService;
    @Autowired CompetitionParticipantService participantService;

    private MockMvc mvc;
    private UserEntity host;
    private UserEntity player;
    private UserEntity other;
    private CompetitionEntity competition;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        host = user("Host", UserRole.CREATOR);
        player = user("Ana", UserRole.USER);
        other = user("Dan", UserRole.USER);
        QuizEntity quiz = quizzes.save(QuizEntity.builder()
                .author(host).name("Capitale").capacity(1).build());
        competition = competitionService.createCompetition(
                CreateCompetitionRequest.builder().quizId(quiz.getId()).build(), host);
    }

    private UserEntity user(String name, UserRole role) {
        return users.save(UserEntity.builder().name(name).role(role)
                .email(UUID.randomUUID() + "@example.com").password("unused").build());
    }

    private MockHttpSession session(UserEntity user) {
        var session = new MockHttpSession();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                user.getEmail(), null, List.of()));
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }

    private ResultActions join(UserEntity user, String code) throws Exception {
        var session = session(user);
        var request = mvc.perform(get("/csrf").session(session)).andReturn().getRequest();
        var token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        return mvc.perform(post("/competitions/join").session(session)
                .header(token.getHeaderName(), token.getToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\"}"));
    }

    private ResultActions lobby(UserEntity user) throws Exception {
        return mvc.perform(get("/competitions/{id}/lobby", competition.getId()).session(session(user)));
    }

    @Test
    void hostDoesNotTakeASeatAndRepeatedJoinReturnsTheSameCompetition() throws Exception {
        join(host, competition.getCode()).andExpect(status().isOk());
        lobby(host).andExpect(status().isOk()).andExpect(jsonPath("$.participants").isEmpty());
        join(player, competition.getCode().toLowerCase(Locale.ROOT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(competition.getId()))
                .andExpect(jsonPath("$.quizName").value("Capitale"))
                .andExpect(jsonPath("$.questions").doesNotExist());
        join(player, competition.getCode()).andExpect(status().isOk());
        join(other, competition.getCode()).andExpect(status().isConflict());

        lobby(player).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.participants.length()").value(1))
                .andExpect(jsonPath("$.participants[0].id").value(player.getId()))
                .andExpect(jsonPath("$.participants[0].email").doesNotExist())
                .andExpect(jsonPath("$.participants[0].password").doesNotExist());
        lobby(host).andExpect(jsonPath("$.participants[0].name").value("Ana"));
        assertNotNull(participants.findAllByCompetitionIdOrderByJoinedAtAscIdAsc(competition.getId())
                .get(0).getJoinedAt());
    }

    @Test
    void onlyHostAndMembersCanSeeLobbyAndCsrfIsRequiredToJoin() throws Exception {
        mvc.perform(get("/competitions/{id}/lobby", competition.getId())).andExpect(status().isUnauthorized());
        lobby(other).andExpect(status().isForbidden());
        mvc.perform(get("/competitions/-1/lobby").session(session(host))).andExpect(status().isNotFound());
        mvc.perform(post("/competitions/join").session(session(player))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + competition.getCode() + "\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsMalformedUnknownAndClosedCompetitions() throws Exception {
        join(player, "AB").andExpect(status().isBadRequest());
        join(player, "000000").andExpect(status().isNotFound());
        for (var status : List.of(CompetitionStatus.IN_PROGRESS, CompetitionStatus.FINISHED)) {
            competition.setStatus(status);
            competitions.save(competition);
            join(player, competition.getCode()).andExpect(status().isConflict());
        }
        assertEquals(0, participants.countByCompetitionId(competition.getId()));
    }

    @Test
    void onlyOnePlayerCanGetTheLastSeat() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var first = executor.submit(() -> tryJoin(player, start));
            var second = executor.submit(() -> tryJoin(other, start));
            start.countDown();
            var results = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertTrue(results.contains(HttpStatus.OK));
            assertTrue(results.contains(HttpStatus.CONFLICT));
            assertEquals(1, participants.countByCompetitionId(competition.getId()));
        } finally {
            executor.shutdownNow();
        }
    }

    private HttpStatus tryJoin(UserEntity user, CountDownLatch start) throws InterruptedException {
        start.await();
        try {
            participantService.joinCompetition(user, competition.getCode());
            return HttpStatus.OK;
        } catch (ResponseStatusException exception) {
            return HttpStatus.valueOf(exception.getStatusCode().value());
        }
    }
}
