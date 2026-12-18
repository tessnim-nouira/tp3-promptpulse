package com.novastack.promptpulse.dto;

import java.util.List;

public record EngineerResponse(
        Long id,
        String fullName,
        String team,
        Long monthlyTokenLimit,
        boolean active,
        List<String> allowedModels
) {
}