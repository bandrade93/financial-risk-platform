package com.example.messaging;

import com.example.domain.Transaction;
import com.example.repository.TransactionRepository;
import com.example.domain.TransactionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@RequiredArgsConstructor
public class TransactionAnalyzedListener {
    private final TransactionRepository repository;
    private static final Logger log = LoggerFactory.getLogger(TransactionAnalyzedListener.class);

    @RabbitListener(
        queues = "transaction.analyzed",
        containerFactory = "rabbitListenerContainerFactory"
    )
    public void handle(TransactionAnalyzedEvent event) {
        log.info(
            "Evento recebido | transactionId: {} riskLevel={}",
            event.transactionId(), 
            event.riskLevel()
        );

        Transaction transaction = repository.findById(event.transactionId())
            .orElseThrow(() ->
                new IllegalStateException("Transaction não encontrada: " + event.transactionId())
            );

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            log.info("Transação {} já processada. Ignorando." + event.transactionId());
            return;
        }

        TransactionStatus status = TransactionStatus.fromRiskLevel(event.riskLevel());

        transaction.setStatus(status);
        repository.save(transaction);

        log.info("Status atualizado | transactionId={} newStatus={}",
            transaction.getId(),
            status
        );
    }
}