package com.novastack.promptpulse.service;

import com.novastack.promptpulse.dto.EngineerResponse;
import com.novastack.promptpulse.dto.QuotaResponse;
import com.novastack.promptpulse.model.Engineer;
import com.novastack.promptpulse.model.LlmModel;
import com.novastack.promptpulse.repository.EngineerRepository;
import com.novastack.promptpulse.repository.UsageLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class EngineerService {

    private final EngineerRepository engineerRepository;
    private final UsageLogRepository usageLogRepository;

    public EngineerService(EngineerRepository engineerRepository, UsageLogRepository usageLogRepository) {
        this.engineerRepository = engineerRepository;
        this.usageLogRepository = usageLogRepository;
    }

    @Transactional(readOnly = true)
    public List<EngineerResponse> getAllEngineers() {
        return engineerRepository.findAll().stream()
                .map(e -> new EngineerResponse(
                        e.getId(),
                        e.getFullName(),
                        e.getTeam(),
                        e.getMonthlyTokenLimit(),
                        e.isActive(),
                        e.getModels().stream().map(LlmModel::getModelName).toList()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public QuotaResponse getEngineerQuota(Long engineerId) {
        Engineer engineer = engineerRepository.findById(engineerId)
                .orElseThrow(() -> new NoSuchElementException("Ingenieur introuvable avec l'id : " + engineerId));

        LocalDate today = LocalDate.now();
        LocalDateTime startOfMonth = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime startOfNextMonth = startOfMonth.plusMonths(1);

        Long consumed = usageLogRepository.sumMonthlyTokensByEngineerId(engineerId, startOfMonth, startOfNextMonth);
        if (consumed == null) {
            consumed = 0L;
        }

        long limit = engineer.getMonthlyTokenLimit();
        long remaining = Math.max(0L, limit - consumed);
        double percentage = limit > 0 ? Math.round((consumed * 100.0 / limit) * 100.0) / 100.0 : 0.0;

        String status;
        if (percentage >= 100.0) {
            status = "Quota reached";
        } else if (percentage >= 80.0) {
            status = "Near limit";
        } else {
            status = "Normal";
        }

        return new QuotaResponse(
                engineer.getId(),
                engineer.getFullName(),
                limit,
                consumed,
                remaining,
                percentage,
                status
        );
    }
}