package com.is.backend.config;

import com.is.backend.domains.entities.ActivityEntity;
import com.is.backend.domains.entities.ActivityType;
import com.is.backend.repositories.ActivityRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class RequestLogFilter extends OncePerRequestFilter {

    private static final int MAX_PATH = 500;
    private static final int MAX_RESPONSE = 2000;

    private final ActivityRepository activityRepository;

    public RequestLogFilter(ActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    // The response of /csrf is a token, so it must not be saved
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().equals("/csrf");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        var wrapped = new ContentCachingResponseWrapper(response);
        var moment = Instant.now();
        boolean completed = false;

        try {
            filterChain.doFilter(request, wrapped);
            completed = true;
        } finally {
            int status = completed ? wrapped.getStatus() : HttpStatus.INTERNAL_SERVER_ERROR.value();
            String body = readBody(wrapped);

            wrapped.copyBodyToResponse();

            saveRequest(request, moment, status, body);
        }
    }

    private void saveRequest(HttpServletRequest request, Instant moment, int status, String body) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return;
        }

        activityRepository.save(ActivityEntity.builder()
                .type(ActivityType.REQUEST)
                .moment(moment)
                .userEmail(authentication.getName())
                .method(request.getMethod())
                .path(shorten(request.getRequestURI(), MAX_PATH))
                .status(status)
                .response(body)
                .build());
    }

    private String readBody(ContentCachingResponseWrapper response) {
        var contentType = response.getContentType();

        if (contentType == null || !contentType.contains("json")) {
            return null;
        }

        return shorten(new String(response.getContentAsByteArray(), StandardCharsets.UTF_8), MAX_RESPONSE);
    }

    private String shorten(String text, int maxLength) {
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }
}
