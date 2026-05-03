package com.excellia.wallet.service;

import com.excellia.wallet.dto.RecommendationDto;
import com.excellia.wallet.entity.Budget;
import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.ProfileRecommendation;
import com.excellia.wallet.entity.Recommendation;
import com.excellia.wallet.entity.Transaction;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.exception.ResourceNotFoundException;
import com.excellia.wallet.repository.BudgetRepository;
import com.excellia.wallet.repository.CategoryRepository;
import com.excellia.wallet.repository.ProfileRecommendationRepository;
import com.excellia.wallet.repository.RecommendationRepository;
import com.excellia.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final RecommendationRepository recommendationRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final ProfileRecommendationRepository profileRecommendationRepository; // <-- AJOUTÉ

    // =============================================
    // MÉTHODES EXISTANTES (inchangées)
    // =============================================

    public List<RecommendationDto> getActiveRecommendations(User user) {
        return recommendationRepository.findByUserIdAndStatusOrderByCreatedAtDesc(user.getId(), "NEW")
                .stream()
                .map(RecommendationDto::fromEntity)
                .collect(Collectors.toList());
    }

    public List<RecommendationDto> getAllRecommendations(User user) {
        return recommendationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(RecommendationDto::fromEntity)
                .collect(Collectors.toList());
    }

    public Recommendation createRecommendation(UUID userId, String type, String title,
                                                String message, Double potentialSavings, String priority) {
        Recommendation rec = Recommendation.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .message(message)
                .potentialSavings(potentialSavings != null
                        ? BigDecimal.valueOf(potentialSavings)
                        : null)
                .priority(priority)
                .status("NEW")
                .build();
        return recommendationRepository.save(rec);
    }

    @Transactional
    public RecommendationDto apply(User user, UUID id) {
        return updateStatus(user, id, "APPLIED");
    }

    @Transactional
    public RecommendationDto dismiss(User user, UUID id) {
        return updateStatus(user, id, "DISMISSED");
    }

    private RecommendationDto updateStatus(User user, UUID id, String newStatus) {
        Recommendation rec = recommendationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recommandation non trouvée"));

        if (!rec.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Recommandation non trouvée");
        }

        rec.setStatus(newStatus);
        return RecommendationDto.fromEntity(recommendationRepository.save(rec));
    }

    private boolean shouldSkip(UUID userId, String type, String title) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<Recommendation> recent = recommendationRepository
                .findByUserIdAndTypeAndCreatedAtAfter(userId, type, cutoff);
        for (Recommendation r : recent) {
            if (r.getTitle() != null && r.getTitle().equals(title)) {
                return true;
            }
        }
        return false;
    }

    private Recommendation createIfAbsent(UUID userId, String type, String title,
                                          String message, Double potentialSavings, String priority) {
        if (shouldSkip(userId, type, title)) return null;
        return createRecommendation(userId, type, title, message, potentialSavings, priority);
    }

    private void addIfCreated(List<Recommendation> list, Recommendation r) {
        if (r != null) list.add(r);
    }

    // =============================================
    // NOUVELLE MÉTHODE : RECOMMANDATIONS BASÉES SUR LE PROFIL ETL
    // =============================================
    
    private List<RecommendationDto> getRecommendationsByProfileType(User user) {
        if (user.getProfileType() == null || user.getProfileType().isEmpty()) {
            return List.of(); // Pas de profil assigné
        }
        
        ProfileRecommendation profileRec = profileRecommendationRepository
                .findByProfil(user.getProfileType())
                .orElse(profileRecommendationRepository.findByProfil("Client régulier")
                        .orElse(null));
        
        if (profileRec == null) {
            return List.of();
        }
        
        List<RecommendationDto> recommendations = new ArrayList<>();
        
        // Vérifier si ces recommandations existent déjà récemment
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<Recommendation> existing = recommendationRepository
                .findByUserIdAndTypeAndCreatedAtAfter(user.getId(), "PROFILE", cutoff);
        
        boolean rec1Exists = existing.stream().anyMatch(r -> 
            r.getMessage() != null && r.getMessage().equals(profileRec.getRecommendation1()));
        boolean rec2Exists = existing.stream().anyMatch(r -> 
            r.getMessage() != null && r.getMessage().equals(profileRec.getRecommendation2()));
        boolean rec3Exists = existing.stream().anyMatch(r -> 
            r.getMessage() != null && r.getMessage().equals(profileRec.getRecommendationAlert()));
        
        if (!rec1Exists && profileRec.getRecommendation1() != null) {
            recommendations.add(RecommendationDto.builder()
                    .id(UUID.randomUUID().toString())
                    .type("PROFILE")
                    .title("🎁 Offre spéciale " + user.getProfileType())
                    .message(profileRec.getRecommendation1())
                    .priority("HIGH")
                    .status("NEW")
                    .createdAt(LocalDateTime.now())
                    .build());
        }
        
        if (!rec2Exists && profileRec.getRecommendation2() != null) {
            recommendations.add(RecommendationDto.builder()
                    .id(UUID.randomUUID().toString())
                    .type("PROFILE")
                    .title("💡 Conseil personnalisé")
                    .message(profileRec.getRecommendation2())
                    .priority("MEDIUM")
                    .status("NEW")
                    .createdAt(LocalDateTime.now())
                    .build());
        }
        
        if (!rec3Exists && profileRec.getRecommendationAlert() != null) {
            recommendations.add(RecommendationDto.builder()
                    .id(UUID.randomUUID().toString())
                    .type("PROFILE_ALERT")
                    .title("⚠️ Alerte importante")
                    .message(profileRec.getRecommendationAlert())
                    .priority("HIGH")
                    .status("NEW")
                    .createdAt(LocalDateTime.now())
                    .build());
        }
        
        return recommendations;
    }

    // =============================================
    // MÉTHODE GÉNÉRER RECOMMANDATIONS (MODIFIÉE)
    // =============================================

    @Transactional
    public List<RecommendationDto> generateRecommendations(User user) {
        List<Recommendation> created = new ArrayList<>();

        // ========== 1. RECOMMANDATIONS BASÉES SUR LE PROFIL ETL ==========
        List<RecommendationDto> profileRecDtos = getRecommendationsByProfileType(user);
        for (RecommendationDto dto : profileRecDtos) {
            Recommendation rec = createRecommendation(
                user.getId(),
                dto.getType(),
                dto.getTitle(),
                dto.getMessage(),
                null,
                dto.getPriority()
            );
            if (rec != null) created.add(rec);
        }

        // ========== 2. ANALYSE COMPORTEMENTALE EXISTANTE ==========
        List<Transaction> allTx = transactionRepository
                .findByUserIdOrderByTransactionDateDesc(user.getId(), Pageable.unpaged())
                .getContent();

        Map<UUID, Category> categoriesById = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, c -> c));

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startMonth = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime start3Months = now.minusMonths(3).withDayOfMonth(1);

        List<Transaction> last3 = allTx.stream()
                .filter(t -> t.getTransactionDate().isAfter(start3Months))
                .collect(Collectors.toList());

        // 2.1 Dépassements de budget
        String currentMonth = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        List<Budget> budgets = budgetRepository.findByUserIdAndMonth(user.getId(), currentMonth);
        for (Budget b : budgets) {
            BigDecimal spent = transactionRepository.sumExpensesByCategoryAndPeriod(
                    user.getId(), b.getCategoryId(), startMonth, now);
            if (spent == null) spent = BigDecimal.ZERO;

            if (b.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                double ratio = spent.divide(b.getAmount(), 4, RoundingMode.HALF_UP).doubleValue();
                Category cat = categoriesById.get(b.getCategoryId());
                String catName = cat != null ? cat.getName() : "cette catégorie";

                if (ratio >= 1.0) {
                    BigDecimal over = spent.subtract(b.getAmount());
                    addIfCreated(created, createIfAbsent(user.getId(),
                            "BUDGET_EXCEEDED",
                            "Budget dépassé — " + catName,
                            String.format("Vous avez dépassé votre budget %s de %.2f TND ce mois-ci. " +
                                    "Essayez de réduire ces dépenses le mois prochain.", catName, over.doubleValue()),
                            over.doubleValue(),
                            "HIGH"));
                } else if (ratio >= 0.8) {
                    BigDecimal remaining = b.getAmount().subtract(spent);
                    addIfCreated(created, createIfAbsent(user.getId(),
                            "BUDGET_WARNING",
                            "Budget bientôt atteint — " + catName,
                            String.format("Vous avez utilisé %.0f%% de votre budget %s. " +
                                    "Il vous reste %.2f TND pour finir le mois.",
                                    ratio * 100, catName, remaining.doubleValue()),
                            null,
                            "MEDIUM"));
                }
            }
        }

        // 2.2 Taux d'épargne
        BigDecimal income = transactionRepository.sumTotalIncomeByPeriod(user.getId(), startMonth, now);
        BigDecimal expense = transactionRepository.sumTotalExpensesByPeriod(user.getId(), startMonth, now);
        if (income == null) income = BigDecimal.ZERO;
        if (expense == null) expense = BigDecimal.ZERO;

        if (income.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal savings = income.subtract(expense);
            double savingsRate = savings.divide(income, 4, RoundingMode.HALF_UP).doubleValue();

            if (savingsRate < 0) {
                addIfCreated(created, createIfAbsent(user.getId(),
                        "NEGATIVE_SAVINGS",
                        "Vos dépenses dépassent vos revenus",
                        String.format("Ce mois-ci, vos dépenses (%.2f TND) dépassent vos revenus (%.2f TND). " +
                                "Identifiez les postes non-essentiels pour revenir à l'équilibre.",
                                expense.doubleValue(), income.doubleValue()),
                        expense.subtract(income).doubleValue(),
                        "HIGH"));
            } else if (savingsRate < 0.1) {
                double target = income.doubleValue() * 0.2;
                addIfCreated(created, createIfAbsent(user.getId(),
                        "LOW_SAVINGS",
                        "Taux d'épargne faible",
                        String.format("Votre taux d'épargne est de %.0f%%. Les experts recommandent 20%%. " +
                                "Objectif : épargner %.2f TND par mois.", savingsRate * 100, target),
                        target - savings.doubleValue(),
                        "MEDIUM"));
            } else if (savingsRate >= 0.2) {
                addIfCreated(created, createIfAbsent(user.getId(),
                        "GOOD_SAVINGS",
                        "Excellente épargne ! 🎉",
                        String.format("Bravo, vous épargnez %.0f%% de vos revenus ce mois-ci (%.2f TND). " +
                                "Pensez à placer ce surplus pour le faire fructifier.",
                                savingsRate * 100, savings.doubleValue()),
                        null,
                        "LOW"));
            }
        }

        // 2.3 Top catégorie de dépense sur 3 mois
        Map<UUID, BigDecimal> byCategory = new HashMap<>();
        for (Transaction t : last3) {
            if (!"EXPENSE".equals(t.getType())) continue;
            byCategory.merge(t.getCategoryId(), t.getAmount(), BigDecimal::add);
        }

        if (!byCategory.isEmpty()) {
            BigDecimal totalExp = byCategory.values().stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Map.Entry<UUID, BigDecimal> top = byCategory.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .orElse(null);

            if (top != null && totalExp.compareTo(BigDecimal.ZERO) > 0) {
                double share = top.getValue().divide(totalExp, 4, RoundingMode.HALF_UP).doubleValue();
                if (share >= 0.35) {
                    Category cat = categoriesById.get(top.getKey());
                    String catName = cat != null ? cat.getName() : "une catégorie";
                    BigDecimal monthlyAvg = top.getValue().divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
                    double potential = monthlyAvg.doubleValue() * 0.1;
                    addIfCreated(created, createIfAbsent(user.getId(),
                            "TOP_CATEGORY",
                            "Dépense concentrée sur " + catName,
                            String.format("%.0f%% de vos dépenses des 3 derniers mois concernent %s (moy. %.2f TND/mois). " +
                                    "Réduire de 10%% vous ferait économiser ~%.2f TND/mois.",
                                    share * 100, catName, monthlyAvg.doubleValue(), potential),
                            potential,
                            "MEDIUM"));
                }
            }
        }

        // 2.4 Anomalies détectées
        long anomalies = last3.stream().filter(t -> Boolean.TRUE.equals(t.getIsAnomaly())).count();
        if (anomalies >= 3) {
            addIfCreated(created, createIfAbsent(user.getId(),
                    "ANOMALIES_DETECTED",
                    "Plusieurs transactions inhabituelles détectées",
                    String.format("L'IA a repéré %d transactions inhabituelles sur les 3 derniers mois. " +
                            "Vérifiez votre historique pour confirmer qu'elles sont légitimes.", anomalies),
                    null,
                    "HIGH"));
        }

        // 2.5 Peu d'activité — encourager le suivi
        if (allTx.size() < 5) {
            addIfCreated(created, createIfAbsent(user.getId(),
                    "GETTING_STARTED",
                    "Commencez à suivre vos finances",
                    "Ajoutez au moins 10 transactions pour que l'IA puisse analyser vos habitudes " +
                    "et vous proposer des conseils personnalisés.",
                    null,
                    "LOW"));
        }

        return created.stream().map(RecommendationDto::fromEntity).collect(Collectors.toList());
    }
}