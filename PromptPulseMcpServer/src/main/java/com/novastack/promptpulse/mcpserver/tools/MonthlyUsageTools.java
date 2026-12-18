package com.novastack.promptpulse.mcpserver.tools;
import com.novastack.promptpulse.mcpserver.model.Engineer;
import com.novastack.promptpulse.mcpserver.repository.EngineerRepository;
import com.novastack.promptpulse.mcpserver.repository.UsageLogRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

@Component
public class MonthlyUsageTools {

    private final EngineerRepository engineerRepository;
    private final UsageLogRepository usageLogRepository;

    public MonthlyUsageTools(EngineerRepository engineerRepository,
                             UsageLogRepository usageLogRepository) {
        this.engineerRepository = engineerRepository;
        this.usageLogRepository = usageLogRepository;
    }

    @McpTool(
            name = "getMonthlyUsage",
            description = "Get real-time monthly token consumption, quota, remaining tokens, and status for an engineer by full name."
    )
    public String getMonthlyUsage(
            @McpToolParam(description = "Full name of the engineer (e.g. Nour Ben Salem, Yassine Trabelsi, Meriem Jlassi)")
            String fullName) {

        String query = normalize(fullName);
        List<Engineer> all = engineerRepository.findAll();
        Engineer match = findBestMatch(query, all);

        System.out.println("[MCP] getMonthlyUsage('" + fullName + "') -> "
                + (match != null ? match.getFullName() : "NOT FOUND"));

        if (match == null) {
            String available = all.stream().map(Engineer::getFullName).reduce((a, b) -> a + ", " + b).orElse("");
            return "Engineer not found: '" + fullName + "'. Available engineers: " + available;
        }

        YearMonth currentMonth = YearMonth.now();
        LocalDateTime start = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime end = currentMonth.plusMonths(1).atDay(1).atStartOfDay();

        long consumed = usageLogRepository.sumMonthlyTokensByEngineerId(match.getId(), start, end);
        long quota = match.getMonthlyTokenLimit();
        long remaining = Math.max(0, quota - consumed);
        double percent = quota > 0 ? (consumed * 100.0) / quota : 0.0;

        String status;
        if (consumed >= quota) {
            status = "Quota reached";
        } else if (percent >= 80.0) {
            status = "Near limit";
        } else {
            status = "Normal";
        }

        return String.format(Locale.US,
                "Engineer: %s | Consumed this month: %d tokens | Monthly quota: %d tokens | Remaining: %d tokens | Usage: %.1f%% | Status: %s",
                match.getFullName(), consumed, quota, remaining, percent, status);
    }

    private Engineer findBestMatch(String query, List<Engineer> all) {
        if (query.isEmpty()) return null;

        // 1. Correspondance exacte
        for (Engineer e : all) {
            if (normalize(e.getFullName()).equals(query)) return e;
        }
        // 2. Correspondance partielle (ex: "Meriem" ou "Jlassi")
        for (Engineer e : all) {
            String name = normalize(e.getFullName());
            if (name.contains(query) || query.contains(name)) return e;
        }
        // 3. Tolérance aux fautes de frappe (ex: "Meriem Jlasi")
        Engineer best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Engineer e : all) {
            int d = levenshtein(query, normalize(e.getFullName()));
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return bestDist <= 3 ? best : null;
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private int levenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
            }
        }
        return dp[a.length()][b.length()];
    }
}