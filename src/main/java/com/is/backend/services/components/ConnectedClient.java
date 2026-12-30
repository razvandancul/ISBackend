package com.is.backend.services.components;

import jakarta.servlet.http.HttpSession;

import java.time.Instant;

public record ConnectedClient(Long id, HttpSession session, String email, Instant connectedAt) {
}
