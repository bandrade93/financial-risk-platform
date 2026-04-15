package com.example.messaging;

import com.example.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TransactionProducer {
    private final RabbitTemplate rabbitTemplate;

    public void sendTransactionCreated(TransactionCreatedEvent event) {
        rabbitTemplate.convertAndSend(
            "transaction.exchange",
            "transaction.created",
            event,
            message -> {
                message.getMessageProperties()
                    .setHeader("correlationId", event.id().toString());
                return message;
            }
        );
    }
}