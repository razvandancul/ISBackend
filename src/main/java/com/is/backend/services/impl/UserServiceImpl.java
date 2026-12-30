package com.is.backend.services.impl;


import com.is.backend.domains.dto.user.RegisterRequest;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.domains.entities.UserRole;
import com.is.backend.repositories.UserRepository;
import com.is.backend.services.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserEntity createUser(RegisterRequest registerRequest) {
        String email = registerRequest.getEmail().trim().toLowerCase(Locale.ROOT);

        if(userRepository.existsByEmail(email)){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists with this account!"
            );
        }

        UserRole role = switch (registerRequest.getUserRole()) {
            case "USER" -> UserRole.USER;
            case "CREATOR" -> UserRole.CREATOR;
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Role needs to be USER or CREATOR"
            );
        };

        UserEntity user = UserEntity.builder()
                .name(registerRequest.getName())
                .email(email)
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .role(role)
                .build();

        return userRepository.save(user);
    }

    @Override
    public UserEntity findByEmail(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User no longer exists"));
    }
}