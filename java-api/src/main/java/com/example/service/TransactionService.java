package com.example.service;

import com.example.domain.Transaction;
import com.example.dto.TransactionRequestDTO;
import com.example.repository.TransactionRepository;
import com.example.messaging.TransactionProducer;
import com.example.messaging.TransactionCreatedEvent;
import com.example.exception.TransactionNotFoundException;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository repository;
    private final TransactionProducer producer;

    public Transaction create(TransactionRequestDTO request) {
        Transaction transaction = new Transaction();

        transaction.setAmount(request.amount());
        transaction.setCurrency(request.currency());
        transaction.setCreatedAt(LocalDateTime.now());
        transaction.setUpdatedAt(LocalDateTime.now());

        Transaction saved = repository.save(transaction);

        TransactionCreatedEvent event = new TransactionCreatedEvent(
            saved.getId(),
            saved.getAmount(),
            saved.getCurrency()
        );

        producer.sendTransactionCreated(event);

        return saved;
    }

    public List<Transaction> listAll() {
        return repository.findAll();
    }

    public Transaction findById(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new TransactionNotFoundException(id));
    }

    public Transaction update(Long id, Transaction updatedData) {
        Transaction existing = repository.findById(id)
            .orElseThrow(() -> new TransactionNotFoundException(id));

        existing.setAmount(updatedData.getAmount());
        existing.setCurrency(updatedData.getCurrency());

        existing.setUpdatedAt(LocalDateTime.now());

        return repository.save(existing);
    }

    public void delete(Long id) {
        Transaction existing = repository.findById(id)
            .orElseThrow(() -> new TransactionNotFoundException(id));

        repository.delete(existing);
    }
}