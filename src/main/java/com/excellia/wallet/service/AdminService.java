package com.excellia.wallet.service;

import com.excellia.wallet.dto.UserDto;
import com.excellia.wallet.entity.CategoryCorrection;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.exception.ResourceNotFoundException;
import com.excellia.wallet.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final NotificationRepository notificationRepository;
    private final CategoryCorrectionRepository categoryCorrectionRepository;
    private final AiClientService aiClientService;

    public Page<UserDto> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserDto::fromEntity);
    }

    public UserDto getUserById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        return UserDto.fromEntity(user);
    }

    @Transactional
    public UserDto blockUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        user.setActive(false);
        return UserDto.fromEntity(userRepository.save(user));
    }

    @Transactional
    public UserDto unblockUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        user.setActive(true);
        return UserDto.fromEntity(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        userRepository.delete(user);
    }

    public Map<String, Object> getGlobalStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("activeUsers", userRepository.findAll().stream().filter(User::getActive).count());
        stats.put("totalTransactions", transactionRepository.count());
        stats.put("totalBudgets", budgetRepository.count());
        stats.put("totalNotifications", notificationRepository.count());
        stats.put("totalCorrections", categoryCorrectionRepository.count());
        return stats;
    }

    public Map<String, Object> getUserStats(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        var transactions = transactionRepository
                .findByUserIdOrderByTransactionDateDesc(userId, org.springframework.data.domain.Pageable.unpaged())
                .getContent();

        long txCount = transactions.size();
        java.math.BigDecimal totalExpense = transactions.stream()
                .filter(t -> "EXPENSE".equals(t.getType()))
                .map(com.excellia.wallet.entity.Transaction::getAmount)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalIncome = transactions.stream()
                .filter(t -> "INCOME".equals(t.getType()))
                .map(com.excellia.wallet.entity.Transaction::getAmount)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        long anomalies = transactions.stream()
                .filter(t -> Boolean.TRUE.equals(t.getIsAnomaly()))
                .count();

        long budgetCount = budgetRepository.findByUserId(userId).size();
        long notifCount = notificationRepository.countByUserId(userId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("user", UserDto.fromEntity(user));
        stats.put("transactionCount", txCount);
        stats.put("totalExpense", totalExpense);
        stats.put("totalIncome", totalIncome);
        stats.put("balance", totalIncome.subtract(totalExpense));
        stats.put("anomalyCount", anomalies);
        stats.put("budgetCount", budgetCount);
        stats.put("notificationCount", notifCount);
        return stats;
    }

    public Map<String, Object> getAiMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        long total = transactionRepository.count();
        long corrections = categoryCorrectionRepository.count();
        double correctionRate = total > 0 ? (double) corrections / total * 100 : 0.0;

        metrics.put("totalTransactions", total);
        metrics.put("totalCorrections", corrections);
        metrics.put("correctionRate", String.format("%.2f%%", correctionRate));
        metrics.put("pendingTraining", categoryCorrectionRepository.countByUsedForTrainingFalse());

        Map<String, Object> aiHealth = aiClientService.getHealth();
        metrics.put("modelVersion", aiHealth.getOrDefault("modelVersion", "v1.0"));
        metrics.put("modelLoaded", aiHealth.getOrDefault("modelLoaded", false));
        metrics.put("trainedAt", aiHealth.get("trainedAt"));
        metrics.put("totalSamples", aiHealth.getOrDefault("totalSamples", 0));
        metrics.put("accuracy", aiHealth.getOrDefault("accuracy", 0.0));
        metrics.put("f1Macro", aiHealth.getOrDefault("f1Macro", 0.0));
        metrics.put("correctionsIntegrated", aiHealth.getOrDefault("correctionsIntegrated", 0));
        return metrics;
    }

    public Map<String, Object> retrainAiModel() {
        return aiClientService.triggerRetrain(true);
    }

    public Map<String, Object> getAiHistory() {
        return aiClientService.getHistory();
    }

    public List<Map<String, Object>> getTopUsers(int limit) {
        List<User> users = userRepository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : users) {
            long txCount = transactionRepository
                    .findByUserIdOrderByTransactionDateDesc(
                            u.getId(),
                            org.springframework.data.domain.Pageable.unpaged())
                    .getTotalElements();
            Map<String, Object> entry = new HashMap<>();
            entry.put("userId", u.getId().toString());
            entry.put("firstName", u.getFirstName());
            entry.put("lastName", u.getLastName());
            entry.put("phoneNumber", u.getPhoneNumber());
            entry.put("role", u.getRole());
            entry.put("transactionCount", txCount);
            result.add(entry);
        }
        result.sort((a, b) -> Long.compare(
                (long) b.get("transactionCount"),
                (long) a.get("transactionCount")));
        return result.stream().limit(limit).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getSystemAlerts() {
        List<Map<String, Object>> alerts = new ArrayList<>();

        Map<String, Object> aiHealth = aiClientService.getHealth();
        boolean modelLoaded = Boolean.TRUE.equals(aiHealth.get("modelLoaded"));
        if (!modelLoaded) {
            alerts.add(alert("error", "Service IA indisponible",
                    "Le modèle de catégorisation n'est pas chargé.", "HIGH"));
        }

        long totalTx = transactionRepository.count();
        long corrections = categoryCorrectionRepository.count();
        if (totalTx > 20 && totalTx > 0) {
            double rate = (double) corrections / totalTx * 100;
            if (rate > 25) {
                alerts.add(alert("warning", "Taux de correction élevé",
                        String.format("%.1f%% des transactions sont corrigées par les utilisateurs. "
                                + "Un réentraînement est recommandé.", rate),
                        "MEDIUM"));
            }
        }

        long pending = categoryCorrectionRepository.countByUsedForTrainingFalse();
        if (pending >= 10) {
            alerts.add(alert("info", "Corrections en attente",
                    pending + " corrections utilisateur n'ont pas encore été intégrées au modèle.",
                    "LOW"));
        }

        long inactiveUsers = userRepository.findAll().stream()
                .filter(u -> Boolean.FALSE.equals(u.getActive()))
                .count();
        if (inactiveUsers > 0) {
            alerts.add(alert("info", "Utilisateurs bloqués",
                    inactiveUsers + " compte(s) utilisateur sont actuellement bloqués.",
                    "LOW"));
        }

        if (alerts.isEmpty()) {
            alerts.add(alert("success", "Tout va bien",
                    "Aucune alerte système. La plateforme fonctionne normalement.", "INFO"));
        }

        return alerts;
    }

    private Map<String, Object> alert(String type, String title, String message, String severity) {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("type", type);
        a.put("title", title);
        a.put("message", message);
        a.put("severity", severity);
        return a;
    }

    public Map<String, Object> getConfusionMatrix() {
        List<CategoryCorrection> corrections = categoryCorrectionRepository.findAll();
        TreeSet<String> labelsSet = new TreeSet<>();
        for (CategoryCorrection c : corrections) {
            if (c.getAiPrediction() != null) labelsSet.add(c.getAiPrediction());
            if (c.getUserCorrection() != null) labelsSet.add(c.getUserCorrection());
        }
        List<String> labels = new ArrayList<>(labelsSet);

        int n = labels.size();
        int[][] matrix = new int[n][n];
        for (CategoryCorrection c : corrections) {
            int i = labels.indexOf(c.getAiPrediction());
            int j = labels.indexOf(c.getUserCorrection());
            if (i >= 0 && j >= 0) matrix[i][j]++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", labels);
        result.put("matrix", matrix);
        result.put("totalCorrections", corrections.size());
        return result;
    }
}
