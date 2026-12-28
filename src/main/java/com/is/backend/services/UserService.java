package com.is.backend.services;

import com.is.backend.domains.dto.user.RegisterRequest;
import com.is.backend.domains.entities.UserEntity;

public interface UserService {
    UserEntity createUser(RegisterRequest request);
    UserEntity findByEmail(String email);
}
