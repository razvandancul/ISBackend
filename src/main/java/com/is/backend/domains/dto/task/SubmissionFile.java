package com.is.backend.domains.dto.task;

import org.springframework.core.io.Resource;

// Used only between the service and the controller, never sent as JSON.
public record SubmissionFile(Resource resource, String originalName) {
}
