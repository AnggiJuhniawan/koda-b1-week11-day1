package com.koda.kodastore.exception;

import java.io.UncheckedIOException;
import java.sql.SQLException;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
// Kegagalan pemeriksaan status akun, misalnya disabled.
import org.springframework.security.authentication.AccountStatusException;
// Kegagalan infrastruktur saat memuat akun.
import org.springframework.security.authentication.AuthenticationServiceException;
// Kredensial salah atau identitas tidak dikenali.
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.koda.kodastore.categories.exception.CategoryNotFoundException;
import com.koda.kodastore.common.filter.CorrelationIdFilter;
import com.koda.kodastore.notification.exception.NotificationException;
import com.koda.kodastore.product.exception.InvalidProductRequestException;
import com.koda.kodastore.product.exception.ProductNotFoundException;
import com.koda.kodastore.product.exception.ProductRuleViolationException;
import com.koda.kodastore.reservation.exception.ReservationConflicException;
import com.koda.kodastore.reservation.exception.ReservationNotFoundException;
import com.koda.kodastore.storage.exception.AttachmentException;

import lombok.extern.slf4j.Slf4j;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

        @ExceptionHandler(AttachmentException.class)
        public ResponseEntity<ProblemDetail> handleAttachment(
                        AttachmentException e) {

                return problem(
                                e.getStatus(),
                                e.getMessage());
        }

        @ExceptionHandler(ProductNotFoundException.class)
        public ResponseEntity<ProblemDetail> handleNotFound(
                        ProductNotFoundException e) {

                return problem(
                                HttpStatus.NOT_FOUND,
                                e.getMessage());
        }

        @ExceptionHandler(CategoryNotFoundException.class)
        public ResponseEntity<ProblemDetail> handleCategoryNotFound(
                        CategoryNotFoundException e) {
                return problem(HttpStatus.NOT_FOUND, e.getMessage());
        }

        @ExceptionHandler(InvalidProductRequestException.class)
        public ResponseEntity<ProblemDetail> handleInvalidRequest(
                        InvalidProductRequestException e) {

                return problem(
                                HttpStatus.BAD_REQUEST,
                                e.getMessage());
        }

        @ExceptionHandler(ProductRuleViolationException.class)
        public ResponseEntity<ProblemDetail> handleBusinessRule(
                        ProductRuleViolationException e) {

                return problem(
                                HttpStatus.valueOf(422),
                                e.getMessage());
        }

        @ExceptionHandler(MaxUploadSizeExceededException.class)
        public ResponseEntity<ProblemDetail> handleUploadSize(
                        MaxUploadSizeExceededException e) {

                return problem(
                                HttpStatus.CONTENT_TOO_LARGE,
                                "Upload exceeds the allowed size");
        }

        @ExceptionHandler(MissingServletRequestPartException.class)
        public ResponseEntity<ProblemDetail> handleMissingPart(
                        MissingServletRequestPartException e) {

                return problem(
                                HttpStatus.BAD_REQUEST,
                                "Required multipart part is missing");
        }

        @ExceptionHandler(UncheckedIOException.class)
        public ResponseEntity<ProblemDetail> handleStorageError(
                        UncheckedIOException e) {

                log.error(
                                "File processing I/O failure",
                                e);

                return problem(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Unable to process file");
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<ProblemDetail> handleDataIntegrity(
                        DataIntegrityViolationException e) {

                String sqlState = extractSqlState(e);

                // Di handleDataIntegrity, setelah String sqlState = extractSqlState(e).
                log.warn("Database integrity violation: sqlState={}", sqlState);

                if ("23503".equals(sqlState)) {
                        return problem(
                                        HttpStatus.CONFLICT,
                                        "Operation conflicts with related data");
                }

                if ("23505".equals(sqlState)) {
                        return problem(
                                        HttpStatus.CONFLICT,
                                        "The resource conflicts with existing data");
                }

                return problem(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Unable to complete the database operation");
        }

        @ExceptionHandler(DataAccessException.class)
        public ResponseEntity<ProblemDetail> handleDatabaseError(
                        DataAccessException e) {

                // Di handleDatabaseError, batasi informasi yang tercetak pada log latihan.
                log.error("Database operation failed: {}", e.getClass().getSimpleName());

                return problem(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Unable to complete the database operation");
        }

        // ReservationStock
        @ExceptionHandler(ReservationConflicException.class)
        public ResponseEntity<ProblemDetail> handleStockConflict(ReservationConflicException e) {
                return problem(HttpStatus.CONFLICT, e.getMessage());
        }

        @ExceptionHandler(ReservationNotFoundException.class)
        public ResponseEntity<ProblemDetail> handleMissingReservation(ReservationNotFoundException e) {
                return problem(HttpStatus.NOT_FOUND, e.getMessage());
        }

        @ExceptionHandler(OptimisticLockingFailureException.class)
        public ResponseEntity<ProblemDetail> handleStaleVersion() {
                return problem(HttpStatus.CONFLICT, "Data sudah berubah. Muat ulang sebelum menyimpan");
        }
        // End ReservationStock

        @ExceptionHandler(TransactionException.class)
        public ResponseEntity<ProblemDetail> handleTransactionError(
                        TransactionException e) {

                // Di handleTransactionError, hindari menyalin isi exception driver ke layar.
                log.error("Database transaction failed: {}", e.getClass().getSimpleName());

                return problem(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Unable to complete the transaction");
        }

        // Satukan akun nonaktif dan kredensial salah agar responsnya seragam.
        @ExceptionHandler({ BadCredentialsException.class, AccountStatusException.class })
        // Gunakan pembuat ProblemDetail yang sudah ada di kelas ini.
        public ResponseEntity<ProblemDetail> handleLoginFailure() {
                // Hindari mengonfirmasi apakah alamat email terdaftar.
                return problem(HttpStatus.UNAUTHORIZED, "Login gagal. Periksa email dan password.");
        }

        // Kegagalan memuat data akun berbeda dari password salah.
        @ExceptionHandler(AuthenticationServiceException.class)
        // Jangan teruskan detail exception internal ke client.
        public ResponseEntity<ProblemDetail> handleLoginUnavailable() {
                // Beri tahu client bahwa pemeriksaan belum dapat dilakukan.
                return problem(HttpStatus.SERVICE_UNAVAILABLE, "Layanan login belum tersedia.");
        }

        private String extractSqlState(Throwable exception) {
                Throwable current = exception;

                while (current != null) {
                        if (current instanceof SQLException sqlException) {
                                return sqlException.getSQLState();
                        }
                        current = current.getCause();
                }

                return null;
        }

        private ResponseEntity<ProblemDetail> problem(
                        HttpStatus status,
                        String message) {

                ProblemDetail detail = ProblemDetail.forStatusAndDetail(
                                status,
                                message);

                String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);

                if (correlationId != null) {
                        detail.setProperty("correlationId", correlationId);
                }

                return ResponseEntity
                                .status(status)
                                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                                .body(detail);
        }

        @ExceptionHandler(NotificationException.class)
        public ResponseEntity<ProblemDetail> handleNotification(NotificationException e) {
                return problem(e.getStatus(), e.getMessage());
        }
}