package com.koda.kodastore.notification.controllers;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodastore.notification.clients.NotificationClient;
import com.koda.kodastore.notification.dtos.NotificationRequest;
import com.koda.kodastore.notification.dtos.NotificationStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

@Profile("dev")
@RestController
@RequestMapping("/api/v1/demo/notifications")
@RequiredArgsConstructor
public class NotificationDemoController {
    private final NotificationClient client;

    @GetMapping("/{eventId}")
    public NotificationStatus status(
            @PathVariable("eventId") @Pattern(regexp = "EVT-[A-Z0-9]{1,48}") String eventId) {
        return client.geStatus(eventId);
    }

    @PostMapping
    public ResponseEntity<Void> send(
            @Valid @RequestBody NotificationRequest body) {
        client.send(body);
        return ResponseEntity.accepted().build();
    }
}
