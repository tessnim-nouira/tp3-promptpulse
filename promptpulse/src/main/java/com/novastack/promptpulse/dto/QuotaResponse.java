package com.novastack.promptpulse.dto;

public record QuotaResponse(
        Long engineerId,
        String engineerName,
        Long monthlyLimit,
        Long consumedTokens,
        Long remainingTokens,
        double usagePercentage,
        String status
) {
}