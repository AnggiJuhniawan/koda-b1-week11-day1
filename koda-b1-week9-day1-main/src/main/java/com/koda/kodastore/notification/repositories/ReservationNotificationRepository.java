package com.koda.kodastore.notification.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodastore.notification.models.NotificationState;
import com.koda.kodastore.notification.models.ReservationNotification;

public interface ReservationNotificationRepository extends JpaRepository<ReservationNotification, Long> {
        // SELECT * from reservation_notification Where status = 'UNKNOWN' AND id > 0
        // ORDER BY id ASC LIMIT 10;
        @Transactional(readOnly = true)
        List<ReservationNotification> findTop10ByStatusAndIdGreaterThanOrderByIdAsc(
                        NotificationState status,
                        long afterId);

        @Transactional(propagation = Propagation.REQUIRES_NEW)
        @Modifying
        @Query("""
                        update ReservationNotification n set n.status = :target
                        where n.eventId = :eventId
                        and n.status = :expected
                        """)
        int changeStatus(
                        @Param("eventId") String eventId,
                        @Param("expected") NotificationState expected,
                        @Param("target") NotificationState target);
}
