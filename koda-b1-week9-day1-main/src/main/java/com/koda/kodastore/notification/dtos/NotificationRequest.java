package com.koda.kodastore.notification.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record NotificationRequest(
        @NotBlank @Pattern(regexp = "EVT-[A-Z0-9]{1,48}") String eventId,
        @NotBlank String recipientRef,
        @NotBlank String template) {
}
