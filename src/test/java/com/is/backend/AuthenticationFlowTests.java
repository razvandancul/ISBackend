package com.is.backend;

import com.is.backend.config.*;
import com.is.backend.controllers.UserController;
import com.is.backend.domains.entities.*;
import com.is.backend.repositories.UserRepository;
import com.is.backend.services.components.ConnectedClients;
import com.is.backend.services.impl.CustomUserDetailsService;
import com.is.backend.services.impl.UserServiceImpl;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(AuthenticationFlowTests.Config.class)
@WebAppConfiguration
class AuthenticationFlowTests {
    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, PasswordConfig.class, CustomUserDetailsService.class,
            UserServiceImpl.class, UserController.class, QuizProbe.class})
    static class Config {
        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        ConnectedClients connectedClients() {
            return mock(ConnectedClients.class);
        }
    }

    // Isolate authorization from quiz persistence.
    @RestController
    static class QuizProbe {
        @PostMapping("/creeaza-quiz")
        String create() { return "created"; }
    }

    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        reset(users);
        var hash = encoder.encode("password123");
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(
                UserEntity.builder().id(1L).email("user@example.com").name("User")
                        .password(hash).role(UserRole.USER).build()));
        when(users.findByEmail("creator@example.com")).thenReturn(Optional.of(
                UserEntity.builder().id(2L).email("creator@example.com").name("Creator")
                        .password(hash).role(UserRole.CREATOR).build()));
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    private MvcResult csrf(MockHttpSession session) throws Exception {
        var request = get("/csrf");
        if (session != null) request.session(session);
        return mvc.perform(request).andExpect(status().isOk()).andReturn();
    }

    private MockHttpSession session(MvcResult result) {
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private CsrfToken token(MvcResult result) {
        return (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
    }

    private MockHttpSession login(String email) throws Exception {
        var initial = csrf(null);
        var session = session(initial);
        var oldId = session.getId();
        mvc.perform(post("/login").session(session)
                        .with(request -> {
                            request.setRequestedSessionId(session.getId());
                            request.setRequestedSessionIdValid(true);
                            return request;
                        })
                        .header(token(initial).getHeaderName(), token(initial).getToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());
        assertNotEquals(oldId, session.getId(), "Login must rotate the session ID");
        return session;
    }

    @Test
    void loginPersistsIdentityAndLogoutRemovesIt() throws Exception {
        mvc.perform(get("/me")).andExpect(status().isUnauthorized());
        var session = login("USER@example.com");
        mvc.perform(get("/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
        var csrf = csrf(session);
        mvc.perform(post("/logout").session(session)
                        .header(token(csrf).getHeaderName(), token(csrf).getToken()))
                .andExpect(status().isNoContent());
        assertTrue(session.isInvalid());
        mvc.perform(get("/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void incorrectCredentialsDoNotCreateAuthenticatedSession() throws Exception {
        for (String email : new String[]{"user@example.com", "missing@example.com"}) {
            var csrf = csrf(null);
            mvc.perform(post("/login").session(session(csrf))
                            .header(token(csrf).getHeaderName(), token(csrf).getToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + email + "\",\"password\":\"incorrect\"}"))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get("/me").session(session(csrf)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void csrfIsRequiredAndOldTokenIsRejectedAfterLogin() throws Exception {
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isForbidden());
        var csrf = csrf(null);
        var session = session(csrf);
        String oldToken = token(csrf).getToken();
        mvc.perform(post("/login").session(session)
                        .with(request -> {
                            request.setRequestedSessionId(session.getId());
                            request.setRequestedSessionIdValid(true);
                            return request;
                        })
                        .header("X-CSRF-TOKEN", oldToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/logout").session(session).header("X-CSRF-TOKEN", oldToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyCreatorCanCreateQuiz() throws Exception {
        for (String email : new String[]{"user@example.com", "creator@example.com"}) {
            var session = login(email);
            var csrf = csrf(session);
            mvc.perform(post("/creeaza-quiz").session(session)
                            .header(token(csrf).getHeaderName(), token(csrf).getToken()))
                    .andExpect(status().is(email.startsWith("creator") ? 200 : 403));
        }
    }

    @Test
    void registrationHashesPasswordAndRejectsAdmin() throws Exception {
        when(users.save(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity user = invocation.getArgument(0);
            user.setId(3L);
            return user;
        });
        var csrf = csrf(null);
        for (String role : new String[]{"USER", "CREATOR", "ADMIN", "INVALID"}) {
            mvc.perform(post("/register").session(session(csrf))
                            .header(token(csrf).getHeaderName(), token(csrf).getToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Ana\",\"email\":\"ana@example.com\","
                                    + "\"password\":\"password123\",\"userRole\":\"" + role + "\"}"))
                    .andExpect(status().is(role.equals("USER") || role.equals("CREATOR") ? 201 : 400))
                    .andExpect(jsonPath("$.password").doesNotExist());
        }
        verify(users, times(2)).save(argThat(user ->
                encoder.matches("password123", user.getPassword())
                && user.getRole() != UserRole.ADMIN));
    }

    @Test
    void invalidRegistrationAndDuplicateEmailAreRejected() throws Exception {
        var csrf = csrf(null);
        mvc.perform(post("/register").session(session(csrf))
                        .header(token(csrf).getHeaderName(), token(csrf).getToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        when(users.existsByEmail("user@example.com")).thenReturn(true);
        mvc.perform(post("/register").session(session(csrf))
                        .header(token(csrf).getHeaderName(), token(csrf).getToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ana\",\"email\":\"user@example.com\","
                                + "\"password\":\"password123\",\"userRole\":\"USER\"}"))
                .andExpect(status().isConflict());
        verify(users, never()).save(any());
    }

    @Test
    void corsAllowsFrontendCredentialsAndRejectsUnknownOrigin() throws Exception {
        mvc.perform(options("/login")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mvc.perform(options("/login")
                        .header("Origin", "https://untrusted.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
