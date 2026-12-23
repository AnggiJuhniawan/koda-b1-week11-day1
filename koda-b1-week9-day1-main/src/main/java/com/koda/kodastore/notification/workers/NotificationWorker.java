package com.koda.kodastore.notification.workers;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.koda.kodastore.notification.clients.NotificationClient;
import com.koda.kodastore.notification.dtos.NotificationRequest;
import com.koda.kodastore.notification.exception.NotificationException;
import com.koda.kodastore.notification.models.NotificationState;
import com.koda.kodastore.notification.repositories.ReservationNotificationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationWorker {
    private final NotificationClient client;
    private final ReservationNotificationRepository notificationRepository;

    @Async("notificationExecutor")
    public void send(
            NotificationRequest request) {
        String eventId = request.eventId();
        log.info("WORKER: start event={} thread={}", eventId, Thread.currentThread().getName());

        try {
            var result = deliver(request);
            int change = notificationRepository.changeStatus(eventId, NotificationState.PENDING, result);

            if (change != 1) {
                log.warn(
                        "STATUS_NOT_UPDATED event={}", eventId);
                return;
            }
            log.info("WORKER: done event={} status={}", eventId, result);
        } catch (RuntimeException e) {
            log.error("WORKER: done event={} type={}", eventId, e.getClass().getSimpleName());
        }
    }

    private NotificationState deliver(NotificationRequest request) {
        try {
            client.send(request);
        } catch (NotificationException e) {
            log.warn("POST event={} http={}", request.eventId(), e.getStatus().value());
            return switch (e.getStatus()) {
                case BAD_REQUEST, CONFLICT ->
                    NotificationState.REJECTED;
                default ->
                    NotificationState.UNKNOWN;
            };
        }

        try {
            var result = client.geStatus(request.eventId());
            return "QUEUED".equals(result.status())
                    ? NotificationState.QUEUED
                    : NotificationState.UNKNOWN;
        } catch (NotificationException e) {
            log.warn("GET event={} http={}",
                    request.eventId(), e.getStatus().value());
            return NotificationState.UNKNOWN;
        }
    }
}
