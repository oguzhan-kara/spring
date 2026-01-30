package com.ing.accountservice.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                    GLOBAL EXCEPTION HANDLER                                   ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Tum controller'lardan firlayan exception'lari merkezi olarak yakalar.        ║
 * ║ Anlamli hata mesajlari dondurur, stack trace'i gizler.                       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * @RestControllerAdvice NEDIR?
 * ============================
 *
 * @ControllerAdvice + @ResponseBody birlesimi.
 * - Tum controller'lara uygulanir
 * - Exception'lari yakalar ve JSON response doner
 *
 * EXCEPTION HANDLING STRATEJISI
 * =============================
 *
 * 1. Spesifik exception'lar icin ayri handler
 *    @ExceptionHandler(AccountNotFoundException.class)
 *
 * 2. Validation exception'lari icin handler
 *    @ExceptionHandler(MethodArgumentNotValidException.class)
 *
 * 3. Genel exception'lar icin fallback handler
 *    @ExceptionHandler(Exception.class)
 *
 * HTTP STATUS KODLARI
 * ===================
 *
 * 2xx - Basari
 * - 200 OK: Basarili GET, PUT
 * - 201 Created: Basarili POST (kaynak olusturuldu)
 * - 204 No Content: Basarili DELETE
 *
 * 4xx - Client Hatasi
 * - 400 Bad Request: Gecersiz istek (validation hatasi)
 * - 401 Unauthorized: Kimlik dogrulanmadi
 * - 403 Forbidden: Yetki yok
 * - 404 Not Found: Kaynak bulunamadi
 * - 409 Conflict: Cakisma (duplicate key, vb.)
 *
 * 5xx - Server Hatasi
 * - 500 Internal Server Error: Beklenmeyen hata
 * - 503 Service Unavailable: Servis gecici olarak kullanilamiyor
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Hesap bulunamadi hatasi
     *
     * HTTP 404 Not Found doner
     */
    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAccountNotFound(AccountNotFoundException ex) {
        log.error("Hesap bulunamadi: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.NOT_FOUND.value())
                .error("Not Found")
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /**
     * Duplicate hesap hatasi
     *
     * HTTP 409 Conflict doner
     */
    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateAccount(DuplicateAccountException ex) {
        log.error("Duplicate hesap: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.CONFLICT.value())
                .error("Conflict")
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /**
     * Validation hatasi
     *
     * @Valid annotation'i ile isaretli DTO'lardaki validation hatalari burada yakalanir.
     *
     * HTTP 400 Bad Request doner
     *
     * Response ornegi:
     * {
     *   "timestamp": "2024-01-15T10:30:00",
     *   "status": 400,
     *   "error": "Validation Failed",
     *   "message": "Girdi dogrulama hatasi",
     *   "fieldErrors": {
     *     "holderName": "Hesap sahibi adi bos olamaz",
     *     "initialBalance": "Bakiye negatif olamaz"
     *   }
     * }
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        log.error("Validation hatasi: {}", ex.getMessage());

        // Her field icin hata mesajlarini topla
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            fieldErrors.put(fieldName, errorMessage);
        });

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Validation Failed")
                .message("Girdi dogrulama hatasi")
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Illegal argument hatasi
     *
     * Is mantigi kurallarina uyulmadi (ornek: negatif para yatirma)
     * HTTP 400 Bad Request doner
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        log.error("Gecersiz arguman: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Illegal state hatasi
     *
     * Is mantigi kurallarina uyulmadi (ornek: kapali hesaptan para cekme)
     * HTTP 400 Bad Request doner
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(IllegalStateException ex) {
        log.error("Gecersiz durum: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Genel hata handler (Fallback)
     *
     * Yukaridaki handler'lardan hicbiri eslesmezse buraya duser.
     *
     * ONEMLI: Production'da stack trace'i ASLA client'a gondermeyin!
     * - Guvenlik acigi olusturur
     * - Kullaniciya bir sey ifade etmez
     *
     * HTTP 500 Internal Server Error doner
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        // Tum detaylari logla (debugging icin)
        log.error("Beklenmeyen hata: ", ex);

        // Client'a genel mesaj gonder
        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Internal Server Error")
                .message("Bir hata olustu. Lutfen daha sonra tekrar deneyin.")
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    /**
     * HATA RESPONSE SINIFI
     *
     * Tutarli hata response formati icin.
     * Tum exception handler'lar bu formati kullanir.
     */
    @lombok.Getter
    @lombok.Setter
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ErrorResponse {
        private LocalDateTime timestamp;
        private int status;
        private String error;
        private String message;
        private Map<String, String> fieldErrors;
    }
}
