package com.example.config;

import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitConfig {
    public static final String QUEUE = "transaction.created";
    public static final String QUEUE_RETRY = "transaction.retry";
    public static final String EXCHANGE = "transaction.exchange";
    public static final String ROUTING_KEY = "transaction.created";
    public static final String EXCHANGE_RETRY = "transaction.retry.exchange";

    @Bean
    public Queue transactionQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", EXCHANGE_RETRY);
        args.put("x-dead-letter-routing-key", QUEUE_RETRY);
        
        return new Queue(QUEUE, true, false, false, args);
    }

    @Bean
    public Queue retryQueue() {
        Map<String, Object> args = new HashMap<>();

        args.put("x-dead-letter-exchange", EXCHANGE);
        args.put("x-dead-letter-routing-key", ROUTING_KEY);

        args.put("x-message-ttl", 10000);

        return new Queue(QUEUE_RETRY, true, false, false, args);
    }

    @Bean
    public DirectExchange transactionExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    public DirectExchange retryExchange() {
        return new DirectExchange(EXCHANGE_RETRY);
    }

    @Bean
    public Binding binding(
        @Qualifier("transactionQueue") Queue queue,
        @Qualifier("transactionExchange") DirectExchange exchange
    ) {
        return BindingBuilder
            .bind(queue)
            .to(exchange)
            .with(ROUTING_KEY);
    }

    @Bean
    public Binding analyzedBinding(
        @Qualifier("analyzedQueue") Queue analyzedQueue,
        @Qualifier("transactionExchange") DirectExchange transactionExchange
    ) {
        return BindingBuilder
            .bind(analyzedQueue)
            .to(transactionExchange)
            .with("transaction.analyzed");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public Queue analyzedQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", "transaction.dlx");
        args.put("x-dead-letter-routing-key", "transaction.analyzed.dlq");

        return new Queue("transaction.analyzed", true, false, false, args);
    }

    @Bean
    public Binding retryBinding(
        @Qualifier("retryQueue") Queue queue,
        @Qualifier("retryExchange") DirectExchange exchange
    ) {
        return BindingBuilder
            .bind(queue)
            .to(exchange)
            .with(QUEUE_RETRY);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange("transaction.dlx");
    }

    @Bean
    public Queue analyzedDeadLetterQueue() {
        return new Queue("transaction.analyzed.dlq", true);
    }

    @Bean
    public Binding dlqBinding(
        @Qualifier("analyzedDeadLetterQueue") Queue queue,
        @Qualifier("deadLetterExchange") DirectExchange exchange
    ) {
        return BindingBuilder
            .bind(queue)
            .to(exchange)
            .with("transaction.analyzed.dlq");
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
        ConnectionFactory connectionFactory,
        Jackson2JsonMessageConverter messageConverter
    ) {
        SimpleRabbitListenerContainerFactory factory = 
            new SimpleRabbitListenerContainerFactory();

        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter);

        factory.setDefaultRequeueRejected(false);

        factory.setPrefetchCount(1);

        return factory;
    }
}