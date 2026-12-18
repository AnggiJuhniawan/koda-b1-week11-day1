package com.koda.kodastore.notification.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodastore.notification.models.NotificationState;
import com.koda.kodastore.notification.models.ReservationNotification;

public interface ReservationNotificationRepository extends JpaRepository<ReservationNotification, Long> {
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
