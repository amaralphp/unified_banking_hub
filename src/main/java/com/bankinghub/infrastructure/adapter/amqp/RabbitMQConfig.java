package com.bankinghub.infrastructure.adapter.amqp;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_TRANSACTIONS = "banking.transactions.exchange";
    public static final String EXCHANGE_WEBHOOKS = "banking.webhooks.exchange";
    public static final String EXCHANGE_DEAD_LETTER = "banking.dlx.exchange";

    public static final String QUEUE_TRANSACTION_CREATED = "banking.transaction.created.queue";
    public static final String QUEUE_TRANSACTION_COMPLETED = "banking.transaction.completed.queue";
    public static final String QUEUE_WEBHOOK_CALLBACK = "banking.webhook.callback.queue";
    public static final String QUEUE_DEAD_LETTER = "banking.dlx.queue";

    public static final String ROUTING_KEY_TRANSACTION_CREATED = "transaction.created";
    public static final String ROUTING_KEY_TRANSACTION_COMPLETED = "transaction.completed";
    public static final String ROUTING_KEY_WEBHOOK = "webhook.callback";
    public static final String ROUTING_KEY_DEAD_LETTER = "dlx.routingkey";

    // -- Exchanges --

    @Bean
    public DirectExchange transactionExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE_TRANSACTIONS)
            .durable(true)
            .build();
    }

    @Bean
    public DirectExchange webhookExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE_WEBHOOKS)
            .durable(true)
            .build();
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE_DEAD_LETTER)
            .durable(true)
            .build();
    }

    // -- Queues --

    @Bean
    public Queue transactionCreatedQueue() {
        return QueueBuilder.durable(QUEUE_TRANSACTION_CREATED)
            .withArgument("x-dead-letter-exchange", EXCHANGE_DEAD_LETTER)
            .withArgument("x-dead-letter-routing-key", ROUTING_KEY_DEAD_LETTER)
            .withArgument("x-queue-type", "quorum")
            .build();
    }

    @Bean
    public Queue transactionCompletedQueue() {
        return QueueBuilder.durable(QUEUE_TRANSACTION_COMPLETED)
            .withArgument("x-dead-letter-exchange", EXCHANGE_DEAD_LETTER)
            .withArgument("x-dead-letter-routing-key", ROUTING_KEY_DEAD_LETTER)
            .withArgument("x-queue-type", "quorum")
            .build();
    }

    @Bean
    public Queue webhookCallbackQueue() {
        return QueueBuilder.durable(QUEUE_WEBHOOK_CALLBACK)
            .withArgument("x-dead-letter-exchange", EXCHANGE_DEAD_LETTER)
            .withArgument("x-dead-letter-routing-key", ROUTING_KEY_DEAD_LETTER)
            .withArgument("x-queue-type", "quorum")
            .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(QUEUE_DEAD_LETTER).build();
    }

    // -- Bindings --

    @Bean
    public Binding transactionCreatedBinding() {
        return BindingBuilder.bind(transactionCreatedQueue())
            .to(transactionExchange())
            .with(ROUTING_KEY_TRANSACTION_CREATED);
    }

    @Bean
    public Binding transactionCompletedBinding() {
        return BindingBuilder.bind(transactionCompletedQueue())
            .to(transactionExchange())
            .with(ROUTING_KEY_TRANSACTION_COMPLETED);
    }

    @Bean
    public Binding webhookCallbackBinding() {
        return BindingBuilder.bind(webhookCallbackQueue())
            .to(webhookExchange())
            .with(ROUTING_KEY_WEBHOOK);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
            .to(deadLetterExchange())
            .with(ROUTING_KEY_DEAD_LETTER);
    }

    // -- Message Converter --

    @Bean
    public MessageConverter jsonMessageConverter() {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    // -- RabbitTemplate --

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        var template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        template.setExchange(EXCHANGE_TRANSACTIONS);
        template.setRetryTemplate(retryTemplate());
        template.setMandatory(true);
        return template;
    }

    private RetryTemplate retryTemplate() {
        var retry = new RetryTemplate();
        var backOff = new ExponentialBackOffPolicy();
        backOff.setInitialInterval(1000);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(10000);
        retry.setBackOffPolicy(backOff);
        var policy = new SimpleRetryPolicy();
        policy.setMaxAttempts(3);
        retry.setRetryPolicy(policy);
        return retry;
    }
}
