package com.is.backend.domains.dto.user;

import com.is.backend.domains.entities.UserRole;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class UserResponse {

    private Long id;

    private String email;

    private String name;

    private UserRole role;
}
