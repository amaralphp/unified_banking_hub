package com.bankinghub.infrastructure.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

@Configuration
public class Resilience4jConfig {

    private static final Logger log = LoggerFactory.getLogger(Resilience4jConfig.class);

    private static final String[] BANKS = {"santander-bank", "itau-bank", "bradesco-bank", "banco-brasil-bank"};

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        var config = CircuitBreakerConfig.custom()
            .slidingWindowSize(10)
            .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.TIME_BASED)
            .minimumNumberOfCalls(5)
            .failureRateThreshold(50)
            .waitDurationInOpenState(Duration.ofSeconds(30))
            .permittedNumberOfCallsInHalfOpenState(3)
            .automaticTransitionFromOpenToHalfOpenEnabled(true)
            .recordExceptions(Throwable.class)
            .build();

        var registry = CircuitBreakerRegistry.of(config);
        log.info("CircuitBreaker registry created with default config");

        return registry;
    }

    @Bean
    public Map<String, CircuitBreaker> circuitBreakers(CircuitBreakerRegistry registry) {
        var circuitBreakers = Map.of(
            "santander-bank", registry.circuitBreaker("santander-bank"),
            "itau-bank", registry.circuitBreaker("itau-bank"),
            "bradesco-bank", registry.circuitBreaker("bradesco-bank"),
            "banco-brasil-bank", registry.circuitBreaker("banco-brasil-bank")
        );

        circuitBreakers.forEach((name, cb) -> {
            cb.getEventPublisher()
                .onStateTransition(event ->
                    log.info("CircuitBreaker {}: state changed from {} to {}",
                        name, event.getStateTransition().getFromState(),
                        event.getStateTransition().getToState()))
                .onError(event ->
                    log.warn("CircuitBreaker {}: error recorded", name));
        });

        log.info("Created {} circuit breakers for bank integrations", circuitBreakers.size());
        return circuitBreakers;
    }

    @Bean
    public RetryRegistry retryRegistry() {
        var config = RetryConfig.custom()
            .maxAttempts(3)
            .waitDuration(Duration.ofMillis(500))
            .retryExceptions(java.io.IOException.class, org.springframework.web.reactive.function.client.WebClientRequestException.class)
            .build();

        return RetryRegistry.of(config);
    }

    @Bean
    public Map<String, Retry> retries(RetryRegistry registry) {
        return Map.of(
            "santander-bank", registry.retry("santander-bank"),
            "itau-bank", registry.retry("itau-bank"),
            "bradesco-bank", registry.retry("bradesco-bank"),
            "banco-brasil-bank", registry.retry("banco-brasil-bank")
        );
    }

    @Bean
    public TimeLimiterRegistry timeLimiterRegistry() {
        var config = TimeLimiterConfig.custom()
            .timeoutDuration(Duration.ofSeconds(5))
            .cancelRunningFuture(true)
            .build();

        return TimeLimiterRegistry.of(config);
    }

    @Bean
    public Map<String, TimeLimiter> timeLimiters(TimeLimiterRegistry registry) {
        return Map.of(
            "santander-bank", registry.timeLimiter("santander-bank"),
            "itau-bank", registry.timeLimiter("itau-bank"),
            "bradesco-bank", registry.timeLimiter("bradesco-bank"),
            "banco-brasil-bank", registry.timeLimiter("banco-brasil-bank")
        );
    }
}
