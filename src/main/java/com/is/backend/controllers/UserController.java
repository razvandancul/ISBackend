package com.is.backend.controllers;

import com.is.backend.domains.dto.user.LoginRequest;
import com.is.backend.domains.dto.user.RegisterRequest;
import com.is.backend.domains.dto.user.UserResponse;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.services.UserService;
import com.is.backend.services.components.ConnectedClients;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class UserController {
    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final ConnectedClients connectedClients;

    public UserController(UserService userService,
                          AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository,
                          SessionAuthenticationStrategy sessionAuthenticationStrategy, ConnectedClients connectedClients) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.connectedClients = connectedClients;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(userService.createUser(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(
            @Valid @RequestBody LoginRequest credentials,
            HttpServletRequest request, HttpServletResponse response) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            credentials.getEmail(), credentials.getPassword()));

            UserResponse user = toResponse(userService.findByEmail(authentication.getName()));
            sessionAuthenticationStrategy.onAuthentication(authentication, request, response);

            var context = SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);

            SecurityContextHolder.setContext(context);

            securityContextRepository.saveContext(context, request, response);

            connectedClients.connect(request.getSession(), user.getEmail());

            return ResponseEntity.ok(user);
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Email or password are incorrect!");
        }
    }

    @GetMapping("/me")
    public UserResponse currentUser(Authentication authentication) {
        return toResponse(userService.findByEmail(authentication.getName()));
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    private UserResponse toResponse(UserEntity user) {
        return new UserResponse(
                user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
