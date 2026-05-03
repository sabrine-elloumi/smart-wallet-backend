package com.excellia.wallet.config;

import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.repository.CategoryRepository;
import com.excellia.wallet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        initCategories();
        initAdminUser();
    }

    private void initCategories() {
        if (categoryRepository.findByIsSystemTrue().isEmpty()) {
            log.info("Initialisation des catégories système...");

            List<Category> categories = List.of(
                    Category.builder().name("Alimentation").icon("restaurant").color("#4CAF50").isSystem(true).build(),
                    Category.builder().name("Transport").icon("directions_car").color("#2196F3").isSystem(true).build(),
                    Category.builder().name("Loisirs").icon("sports_esports").color("#9C27B0").isSystem(true).build(),
                    Category.builder().name("Sante").icon("local_hospital").color("#F44336").isSystem(true).build(),
                    Category.builder().name("Factures").icon("receipt").color("#FF9800").isSystem(true).build(),
                    Category.builder().name("Vetements").icon("checkroom").color("#E91E63").isSystem(true).build(),
                    Category.builder().name("Education").icon("school").color("#00BCD4").isSystem(true).build(),
                    Category.builder().name("Logement").icon("home").color("#795548").isSystem(true).build(),
                    Category.builder().name("Voyages").icon("flight").color("#009688").isSystem(true).build(),
                    Category.builder().name("Revenu").icon("payments").color("#388E3C").isSystem(true).build(),
                    Category.builder().name("Autre").icon("category").color("#9E9E9E").isSystem(true).build()
            );

            categoryRepository.saveAll(categories);
            log.info("{} catégories système créées", categories.size());
        } else {
            log.info("Catégories système déjà présentes");
        }
    }

    private void initAdminUser() {
        String adminPhone = "+21600000000";
        if (!userRepository.existsByPhoneNumber(adminPhone)) {
            log.info("Création du compte administrateur par défaut...");

            User admin = User.builder()
                    .phoneNumber(adminPhone)
                    .password(passwordEncoder.encode("Admin123"))
                    .firstName("Admin")
                    .lastName("System")
                    .email("admin@excellia.tn")
                    .role("ADMIN")
                    .active(true)
                    .preferredCurrency("TND")
                    .preferredLanguage("fr")
                    .darkMode(false)
                    .build();

            userRepository.save(admin);
            log.info("Compte admin créé : phoneNumber={}, password=Admin123", adminPhone);
        } else {
            log.info("Compte admin déjà présent");
        }
    }
}
