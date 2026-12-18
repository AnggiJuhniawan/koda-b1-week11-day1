package com.koda.kodastore.reservation.services;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodastore.reservation.dtos.ReservationResponse;
import com.koda.kodastore.reservation.dtos.ReserveStockRequest;
import com.koda.kodastore.reservation.events.ReservationHeld;
import com.koda.kodastore.reservation.exception.ReservationNotFoundException;
import com.koda.kodastore.reservation.models.StockReservation;
import com.koda.kodastore.reservation.repositories.ReservationRepository;
import com.koda.kodastore.reservation.security.CurrentAccount;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class ReservationService {
    private static final Duration HOLD_TIME = Duration.ofMinutes(10);
    private final ApplicationEventPublisher publisher;
    private final CurrentAccount currentAccount;
    private final StockService stockService;
    private final ReservationRepository reservationRepository;

    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
    public ReservationResponse reserve(ReserveStockRequest request) {
        long ownerId = currentAccount.requireAny("CUSTOMER");
        stockService.take(request.productId(), request.quantity());
        Instant deadline = Instant.now().plus(HOLD_TIME).truncatedTo(ChronoUnit.MILLIS);
        var row = new StockReservation(ownerId,
                request.productId(), request.quantity(), deadline);
        var saved = reservationRepository.save(row);

        // Membuat EvendId untuk kejadian ini
        String eventId = "EVT-" + UUID.randomUUID()
                .toString()
                .toUpperCase(Locale.ROOT);
        // Membuat Object Reservation Held
        var event = new ReservationHeld(
                eventId,
                saved.getId(),
                ownerId);
        // Menerima/Menerbitkan Event ketika transaksi masih berlangsung
        publisher.publishEvent(event);

        return ReservationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ReservationResponse findMine(long id) {
        long ownerId = currentAccount.requireAny("CUSTOMER");
        return reservationRepository.findByIdAndOwnerId(id, ownerId)
                .map(ReservationResponse::from)
                .orElseThrow(ReservationNotFoundException::new);
    }
}
