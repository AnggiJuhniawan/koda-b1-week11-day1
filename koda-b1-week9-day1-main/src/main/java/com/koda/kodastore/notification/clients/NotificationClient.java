package com.koda.kodastore.notification.clients;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.koda.kodastore.notification.dtos.NotificationRequest;
import com.koda.kodastore.notification.dtos.NotificationStatus;
import com.koda.kodastore.notification.exception.NotificationException;

import io.github.resilience4j.retry.Retry;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class NotificationClient {
    private final RestClient notifClient;
    private final Retry notifRetry;

    private void reject(
            HttpRequest req,
            ClientHttpResponse res) throws IOException {
        throw switch (res.getStatusCode().value()) {
            case 400 -> new NotificationException(HttpStatus.BAD_REQUEST, "Permintaan notifikasi ditolak");
            case 404 -> new NotificationException(HttpStatus.NOT_FOUND, "Notifikasi tidak ditemukan");
            case 409 -> new NotificationException(HttpStatus.CONFLICT, "eventId sudah digunakan untuk isi berbeda");
            case 500 -> new NotificationException(HttpStatus.SERVICE_UNAVAILABLE, "Layanan notifikasi belum tersedia");
            default -> new NotificationException(HttpStatus.BAD_GATEWAY, "Response penyedia tidak sesuai kontrak.");
        };
    }

    private NotificationException translate(RestClientException e) {
        var cauce = e.getMostSpecificCause();
        if (cauce instanceof HttpTimeoutException || cauce instanceof SocketTimeoutException) {
            return new NotificationException(HttpStatus.GATEWAY_TIMEOUT, "Waktu tunggu layanan notifikasi habis");
        }
        return new NotificationException(HttpStatus.BAD_GATEWAY, "Gagal mengakses atau membaca response penyedia");
    }

    private NotificationStatus getOnce(String eventId) {
        try {
            var result = notifClient.get()
                    .uri("/notifications/{eventId}", eventId)
                    .retrieve()
                    .onStatus(s -> s.value() != 200, this::reject)
                    .body(NotificationStatus.class);
            if (result == null
                    || !eventId.equals(result.eventId())
                    || result.status() == null
                    || result.status().isBlank()) {
                throw new NotificationException(HttpStatus.BAD_GATEWAY, "Data status notifikasi tidak valid");
            }
            return result;
        } catch (RestClientException e) {
            throw translate(e);
        }
    }

    public NotificationStatus geStatus(String eventId) {
        return notifRetry.executeSupplier(
                () -> getOnce(eventId));
    }

    public void send(NotificationRequest body) {
        try {
            notifClient.post().uri("/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Idempotency-Key", body.eventId())
                    .body(body)
                    .retrieve()
                    .onStatus(s -> s.value() != 200, this::reject)
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw translate(e);
        }
    }
}
