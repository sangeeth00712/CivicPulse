package com.civicpulse.user;

import jakarta.validation.constraints.NotNull;

public record UpdateWorkerStatusRequest(
        @NotNull(message = "Active flag is required")
        Boolean active
) {}
