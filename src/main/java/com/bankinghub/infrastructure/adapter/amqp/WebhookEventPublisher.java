package com.bankinghub.infrastructure.adapter.amqp;

import com.bankinghub.application.event.WebhookEvent;
import com.bankinghub.application.port.output.WebhookPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
public class WebhookEventPublisher implements WebhookPublisher {

    private static final Logger log = LoggerFactory.getLogger(WebhookEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public WebhookEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public Mono<Void> publish(WebhookEvent event) {
        return Mono.fromRunnable(() -> {
                try {
                    rabbitTemplate.convertAndSend(
                        RabbitMQConfig.EXCHANGE_WEBHOOKS,
                        RabbitMQConfig.ROUTING_KEY_WEBHOOK,
                        event
                    );
                    log.info("Webhook event published: type={}, transactionId={}, status={}",
                        event.eventType(), event.transactionId(), event.status());
                } catch (Exception e) {
                    log.error("Failed to publish webhook event to RabbitMQ: {}", e.getMessage());
                    throw e;
                }
            })
            .subscribeOn(Schedulers.boundedElastic())
            .then();
    }
}
