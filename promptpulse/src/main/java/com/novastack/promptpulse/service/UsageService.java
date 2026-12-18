package com.novastack.promptpulse.service;

import com.novastack.promptpulse.dto.UsageRequest;
import com.novastack.promptpulse.dto.UsageResponse;
import com.novastack.promptpulse.model.Engineer;
import com.novastack.promptpulse.model.LlmModel;
import com.novastack.promptpulse.model.UsageLog;
import com.novastack.promptpulse.repository.EngineerRepository;
import com.novastack.promptpulse.repository.LlmModelRepository;
import com.novastack.promptpulse.repository.UsageLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class UsageService {

    private final UsageLogRepository usageLogRepository;
    private final EngineerRepository engineerRepository;
    private final LlmModelRepository llmModelRepository;

    public UsageService(UsageLogRepository usageLogRepository,
                        EngineerRepository engineerRepository,
                        LlmModelRepository llmModelRepository) {
        this.usageLogRepository = usageLogRepository;
        this.engineerRepository = engineerRepository;
        this.llmModelRepository = llmModelRepository;
    }

    @Transactional(readOnly = true)
    public List<UsageResponse> getAllUsages() {
        return usageLogRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UsageResponse recordUsage(UsageRequest request) {
        if (request == null || request.engineerId() == null || request.modelId() == null) {
            throw new IllegalArgumentException("engineerId et modelId sont obligatoires.");
        }
        if (request.inputTokens() == null || request.outputTokens() == null
                || request.inputTokens() < 0 || request.outputTokens() < 0) {
            throw new IllegalArgumentException("Les quantites de tokens doivent etre positives ou nulles.");
        }
        if (request.purpose() == null || request.purpose().isBlank()) {
            throw new IllegalArgumentException("Le motif (purpose) est obligatoire.");
        }

        Engineer engineer = engineerRepository.findById(request.engineerId())
                .orElseThrow(() -> new NoSuchElementException("Ingenieur introuvable avec l'id : " + request.engineerId()));

        LlmModel model = llmModelRepository.findById(request.modelId())
                .orElseThrow(() -> new NoSuchElementException("Modele introuvable avec l'id : " + request.modelId()));

        if (!engineer.isActive()) {
            throw new IllegalArgumentException("L'ingenieur n'est pas actif.");
        }
        if (!model.isActive()) {
            throw new IllegalArgumentException("Le modele IA n'est pas actif.");
        }

        UsageLog log = new UsageLog(
                engineer,
                model,
                request.inputTokens(),
                request.outputTokens(),
                request.purpose().trim(),
                LocalDateTime.now()
        );

        UsageLog saved = usageLogRepository.save(log);
        return toResponse(saved);
    }

    private UsageResponse toResponse(UsageLog log) {
        return new UsageResponse(
                log.getId(),
                log.getEngineer().getId(),
                log.getEngineer().getFullName(),
                log.getModel().getId(),
                log.getModel().getModelName(),
                log.getModel().getProvider(),
                log.getInputTokens(),
                log.getOutputTokens(),
                log.getInputTokens() + log.getOutputTokens(),
                log.getPurpose(),
                log.getUsedAt()
        );
    }
}