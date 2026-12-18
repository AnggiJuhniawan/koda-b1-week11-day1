package com.koda.kodastore.reservation.controllers;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodastore.reservation.dtos.ReserveStockRequest;
import com.koda.kodastore.reservation.services.ReservationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Profile("dev")
@RestController
@RequiredArgsConstructor
public class ReservationRollbackDemoController {
    private final TransactionTemplate transactionTemplate;
    private final ReservationService service;

    @PostMapping("/api/v1/demo/reservations/rollback")
    public ResponseEntity<Void> rollback(@Valid @RequestBody ReserveStockRequest body) {
        transactionTemplate.executeWithoutResult(tx -> {
            service.reserve(body);
            tx.setRollbackOnly();
        });
        return ResponseEntity.noContent().build();
    }

}
