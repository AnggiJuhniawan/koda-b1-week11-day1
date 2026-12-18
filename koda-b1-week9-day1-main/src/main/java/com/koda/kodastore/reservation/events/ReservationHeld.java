package com.koda.kodastore.reservation.events;

public record ReservationHeld(
        String eventId,
        long reservationId,
        long ownerId) {
}
