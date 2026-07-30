package com.bankinghub.infrastructure.adapter.amqp;

import com.bankinghub.application.event.TransactionCreatedEvent;
import com.bankinghub.application.event.TransactionCompletedEvent;
import com.bankinghub.application.event.WebhookEvent;
import com.bankinghub.application.port.output.WebhookPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);

    private final WebhookPublisher webhookPublisher;

    public TransactionEventConsumer(WebhookPublisher webhookPublisher) {
        this.webhookPublisher = webhookPublisher;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_TRANSACTION_CREATED, concurrency = "3-5")
    public void handleTransactionCreated(TransactionCreatedEvent event) {
        log.info("Received transaction created event: transactionId={}, bankCode={}, type={}",
            event.transactionId(), event.bankCode(), event.type());

        try {
            var webhookEvent = WebhookEvent.fromTransactionCreated(event);
            webhookPublisher.publish(webhookEvent)
                .doOnSuccess(v -> log.info("Forwarded created event to webhook queue: {}", event.transactionId()))
                .doOnError(e -> log.error("Failed to forward created event: {}", e.getMessage()))
                .subscribe();
        } catch (Exception e) {
            log.error("Error processing transaction created event: {}", e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_TRANSACTION_COMPLETED, concurrency = "3-5")
    public void handleTransactionCompleted(TransactionCompletedEvent event) {
        log.info("Received transaction completed event: transactionId={}, status={}, externalId={}",
            event.transactionId(), event.status(), event.externalId());

        try {
            var webhookEvent = WebhookEvent.fromTransactionCompleted(event);
            webhookPublisher.publish(webhookEvent)
                .doOnSuccess(v -> log.info("Forwarded completed event to webhook queue: {}", event.transactionId()))
                .doOnError(e -> log.error("Failed to forward completed event: {}", e.getMessage()))
                .subscribe();
        } catch (Exception e) {
            log.error("Error processing transaction completed event: {}", e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_WEBHOOK_CALLBACK, concurrency = "2-4")
    public void handleWebhookCallback(WebhookEvent event) {
        log.info("Received webhook callback event: type={}, transactionId={}, status={}",
            event.eventType(), event.transactionId(), event.status());

        try {
            Thread.sleep(100);
            log.info("Webhook callback processed: {} -> {} for transaction {}",
                event.eventType(), event.status(), event.transactionId());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Webhook callback interrupted: {}", e.getMessage());
        }
    }
}
