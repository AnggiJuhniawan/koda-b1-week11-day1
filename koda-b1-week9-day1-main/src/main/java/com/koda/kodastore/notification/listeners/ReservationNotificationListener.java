package com.koda.kodastore.notification.listeners;

import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.koda.kodastore.notification.dtos.NotificationRequest;
import com.koda.kodastore.notification.models.ReservationNotification;
import com.koda.kodastore.notification.repositories.ReservationNotificationRepository;
import com.koda.kodastore.notification.workers.NotificationWorker;
import com.koda.kodastore.reservation.events.ReservationHeld;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationNotificationListener {
    private final ReservationNotificationRepository notificationRepository;
    // private final NotificationClient client;
    private final NotificationWorker worker;

    private NotificationRequest toRequest(ReservationHeld event) {
        return new NotificationRequest(
                event.eventId(),
                "USER-" + event.ownerId(), "RESERVATION_HELD");
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordPending(ReservationHeld event) {
        var row = new ReservationNotification(
                event.reservationId(), toRequest(event));
        notificationRepository.save(row);

        log.info(
                "Pending event={} reservation={}",
                event.eventId(), event.reservationId());
    }

    // private NotificationState deliver(NotificationRequest request) {
    // try {
    // client.send(request);
    // } catch (NotificationException e) {
    // log.warn("POST event={} http={}", request.eventId(), e.getStatus().value());
    // return switch (e.getStatus()) {
    // case BAD_REQUEST, CONFLICT ->
    // NotificationState.REJECTED;
    // default ->
    // NotificationState.UNKNOWN;
    // };
    // }

    // try {
    // var result = client.geStatus(request.eventId());
    // return "QUEUED".equals(result.status())
    // ? NotificationState.QUEUED
    // : NotificationState.UNKNOWN;
    // } catch (NotificationException e) {
    // log.warn("GET event={} http={}",
    // request.eventId(), e.getStatus().value());
    // return NotificationState.UNKNOWN;
    // }
    // }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(ReservationHeld event) {
        log.info(
                "COMMIT event={} reservation={}",
                event.eventId(),
                event.reservationId());

        try {
            worker.send(toRequest(event));
        } catch (TaskRejectedException e) {
            log.error("SUBMIT_REJECTED event={} status=PENDING", event.eventId());
        }
        // var result = deliver(toRequest(event));
        // int changed = notificationRepository.changeStatus(event.eventId(),
        // NotificationState.PENDING, result);

        // if (changed != 1) {
        // log.warn("STATUS_NOT_UPDATED event={}", event.eventId());
        // return;
        // }
        // log.info(
        // "RESULT event={} status={}",
        // event.eventId(), result);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void afterRollback(ReservationHeld eHeld) {
        log.info("ROLLBACK event={}", eHeld.eventId());
    }
}
