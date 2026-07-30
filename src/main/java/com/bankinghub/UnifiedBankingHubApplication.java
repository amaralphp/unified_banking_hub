package com.bankinghub;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class UnifiedBankingHubApplication {

    private static final Logger log = LoggerFactory.getLogger(UnifiedBankingHubApplication.class);

    public static void main(String[] args) {
        log.info("Starting Unified Banking Hub...");
        SpringApplication.run(UnifiedBankingHubApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        log.info("""
            \n
            ╔══════════════════════════════════════════════════╗
            ║      Unified Banking Hub - Ready                 ║
            ║      Santander | Itaú | Bradesco | BB            ║
            ║      RabbitMQ | PostgreSQL | WebFlux             ║
            ╚══════════════════════════════════════════════════╝
            """);
    }
}
