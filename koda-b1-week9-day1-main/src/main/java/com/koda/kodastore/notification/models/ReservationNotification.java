package com.koda.kodastore.notification.models;

import com.koda.kodastore.notification.dtos.NotificationRequest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "reservation_notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReservationNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 52)
    private String eventId;

    @Column(name = "reservation_id", nullable = false)
    private long reservationId;

    @Column(name = "recipient_ref", nullable = false, length = 64)
    private String recipientRef;

    @Column(nullable = false, length = 64)
    private String template;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private NotificationState status;

    public ReservationNotification(
            long reservationId, NotificationRequest request) {
        this.reservationId = reservationId;
        this.eventId = request.eventId();
        this.recipientRef = request.recipientRef();
        this.template = request.template();
        this.status = NotificationState.PENDING;
    }
}
