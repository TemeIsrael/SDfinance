package com.example.finance.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
@EnableScheduling // tâche planifiée du rapport mensuel
public class FinanceConfig {

    /** Horloge injectable : permet de tester les calculs de période sans dépendre de la date du jour. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
