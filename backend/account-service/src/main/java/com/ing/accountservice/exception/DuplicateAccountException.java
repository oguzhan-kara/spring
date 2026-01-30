package com.ing.accountservice.exception;

/**
 * Ayni hesap numarasi ile kayit olusturulmaya calistiginda firlatilir.
 */
public class DuplicateAccountException extends RuntimeException {

    public DuplicateAccountException(String message) {
        super(message);
    }

    public DuplicateAccountException(String message, Throwable cause) {
        super(message, cause);
    }
}
