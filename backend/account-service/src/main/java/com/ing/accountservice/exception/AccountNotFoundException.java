package com.ing.accountservice.exception;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                      CUSTOM EXCEPTION NEDIR?                                  ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Uygulamaya ozgu hata durumlarini temsil eden exception siniflaridir.         ║
 * ║ Java'nin standart exception'larini extend eder.                              ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * EXCEPTION HIYERARSISI
 * =====================
 *
 * Throwable
 * ├── Error (JVM hatalari - catch etme!)
 * │   ├── OutOfMemoryError
 * │   └── StackOverflowError
 * │
 * └── Exception
 *     ├── Checked Exception (handle etmek ZORUNLU)
 *     │   ├── IOException
 *     │   └── SQLException
 *     │
 *     └── RuntimeException (handle etmek OPSIYONEL)
 *         ├── NullPointerException
 *         ├── IllegalArgumentException
 *         └── AccountNotFoundException (BIZIM EXCEPTION'IMIZ)
 *
 * CHECKED vs UNCHECKED EXCEPTION
 * ==============================
 *
 * Checked Exception:
 * - Compile time'da kontrol edilir
 * - try-catch veya throws ile handle edilmeli
 * - Ornek: IOException, SQLException
 *
 * Unchecked Exception (RuntimeException):
 * - Compile time'da kontrol edilmez
 * - Handle etmek opsiyonel
 * - Ornek: NullPointerException, IllegalArgumentException
 *
 * Modern Java uygulamalarinda RuntimeException tercih edilir cunku:
 * - Kod daha temiz olur
 * - Global exception handler ile merkezi yonetim
 */
public class AccountNotFoundException extends RuntimeException {

    /**
     * Basit hata mesaji ile exception olustur
     *
     * @param message Hata mesaji
     */
    public AccountNotFoundException(String message) {
        super(message);
    }

    /**
     * Hata mesaji ve root cause ile exception olustur
     *
     * @param message Hata mesaji
     * @param cause   Asil sebep (baska bir exception)
     *
     * Cause neden onemli?
     * - Debugging'i kolaylastirir
     * - Exception zincirini takip edebilirsiniz
     * - log.error("Hata", exception) dediginde tum chain gorunur
     */
    public AccountNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
