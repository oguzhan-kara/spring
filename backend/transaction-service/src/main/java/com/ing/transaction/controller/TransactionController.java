package com.ing.transaction.controller;

import com.ing.transaction.dto.TransferRequest;
import com.ing.transaction.entity.Transaction;
import com.ing.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Para transferi REST API controller.
 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Transaction API", description = "Para transferi islemleri")
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/transfer")
    @Operation(summary = "Para transferi yap", description = "Bir hesaptan digerine para transfer eder")
    public ResponseEntity<Transaction> transfer(@Valid @RequestBody TransferRequest request) {
        log.info("POST /api/transactions/transfer - Transfer istegi alindi");
        Transaction transaction = transactionService.transfer(request);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping
    @Operation(summary = "Tum transferleri listele")
    public ResponseEntity<List<Transaction>> getAllTransactions() {
        log.info("GET /api/transactions - Tum transferler istendi");
        return ResponseEntity.ok(transactionService.getAllTransactions());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Transfer detayi getir")
    public ResponseEntity<Transaction> getTransaction(@PathVariable Long id) {
        log.info("GET /api/transactions/{} - Transfer detayi istendi", id);
        return ResponseEntity.ok(transactionService.getTransaction(id));
    }

    @GetMapping("/account/{accountId}")
    @Operation(summary = "Hesaba ait transferleri listele")
    public ResponseEntity<List<Transaction>> getTransactionsByAccount(@PathVariable Long accountId) {
        log.info("GET /api/transactions/account/{} - Hesap transferleri istendi", accountId);
        return ResponseEntity.ok(transactionService.getTransactionsByAccount(accountId));
    }
}
