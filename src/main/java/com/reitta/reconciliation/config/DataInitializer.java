package com.reitta.reconciliation.config;

import com.reitta.reconciliation.entity.Merchant;
import com.reitta.reconciliation.repository.MerchantRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
@Profile("dev")
public class DataInitializer {

    private static final String DEMO_RUC = "20601234567";
    private static final String DEMO_SECRET = "dev-webhook-secret";

    @Bean
    CommandLineRunner seedDemoMerchant(MerchantRepository merchants, PasswordEncoder passwordEncoder) {
        return args -> {
            if (merchants.findByRuc(DEMO_RUC).isEmpty()) {
                String apiKeyHash = passwordEncoder.encode(DEMO_SECRET);
                merchants.save(new Merchant("Comercio Demo SAC", DEMO_RUC, apiKeyHash, DEMO_SECRET));
            }
        };
    }
}
