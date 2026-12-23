package com.koda.kodastore.notification.job;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.koda.kodastore.notification.clients.NotificationClient;
import com.koda.kodastore.notification.exception.NotificationException;
import com.koda.kodastore.notification.models.NotificationState;
import com.koda.kodastore.notification.models.ReservationNotification;
import com.koda.kodastore.notification.repositories.ReservationNotificationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "kodastore.notification.status-job-enabled", havingValue = "true", matchIfMissing = true)
public class NotificationStatusJob {
    private final ReservationNotificationRepository notificationRepository;
    private final NotificationClient client;
    private long lastId = 0L;

    // nextBatch() //mengambil max 10 notif
    // reconcile() // Memerika satu notif kepada provider
    // runBatch() // Menjalankan proses berdasarkan jadwal

    private List<ReservationNotification> nextBatch() {
        var rows = notificationRepository.findTop10ByStatusAndIdGreaterThanOrderByIdAsc(
                NotificationState.UNKNOWN,
                lastId);

        if (rows.isEmpty() && lastId > 0) {
            lastId = 0L;
            rows = notificationRepository.findTop10ByStatusAndIdGreaterThanOrderByIdAsc(
                    NotificationState.UNKNOWN, lastId);
        }
        return rows;
    }

    private void reconcile(String eventId) {
        var remote = client.geStatus(eventId);
        if (!"QUEUED".equals(remote.status())) {
            log.warn("UNCONFIRMED event={}", eventId);
            return;
        }
        int changed = notificationRepository.changeStatus(eventId,
                NotificationState.UNKNOWN,
                NotificationState.QUEUED);

        if (changed == 1) {
            log.info("RECONCILED event={} UNKNOWN -> QUEUED", eventId);
        }
    }

    @Scheduled(initialDelayString = "${kodastore.notification.status-delay-ms:5000}", fixedDelayString = "${kodastore.notification.status-delay-ms:5000}")
    public void runBatch() {
        for (var row : nextBatch()) {
            lastId = row.getId();
            try {
                reconcile(row.getEventId());
            } catch (NotificationException e) {
                log.warn("CHECK_FAILED event={} http={}",
                        row.getEventId(),
                        e.getStatus().value());
            } catch (RuntimeException e) {
                log.error("JOB_ERROR event={} type={}",
                        row.getEventId(),
                        e.getClass().getSimpleName());
            }
        }
    }
}
