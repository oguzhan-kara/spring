package com.ing.accountservice.dto;

import com.ing.accountservice.entity.Account.AccountType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           VALIDATION (DOGRULAMA) NEDIR?                       ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Kullanicidan gelen verilerin gecerliligini kontrol etme islemidir.           ║
 * ║ Spring Boot'ta Jakarta Validation (eski adi Bean Validation) kullanilir.     ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * NEDEN VALIDATION ONEMLI?
 * ========================
 *
 * 1. GUVENLIK
 *    - SQL Injection, XSS gibi saldirilari engeller
 *    - Beklenmeyen verilerin sisteme girmesini onler
 *
 * 2. VERI BUTUNLUGU
 *    - Veritabaninda tutarsiz veri olusmasini engeller
 *    - Is kurallarina uygunlugu saglar
 *
 * 3. KULLANICI DENEYIMI
 *    - Anlasilir hata mesajlari gosterir
 *    - Hatali girisleri erkenden yakalar
 *
 * VALIDATION NASIL CALISIR?
 * =========================
 *
 * 1. DTO'ya validation annotation'lari eklenir (@NotBlank, @Size, vb.)
 * 2. Controller'da @Valid annotation'i kullanilir
 * 3. Validation basarisiz olursa MethodArgumentNotValidException firlatilir
 * 4. Exception handler bu hatay anlasilir bir response'a cevirir
 *
 * ```java
 * @PostMapping
 * public ResponseEntity<AccountDTO> create(@Valid @RequestBody CreateAccountRequest request) {
 *     // @Valid sayesinde request otomatik dogrulanir
 *     // Hatali ise bu metod hic calismaz, exception firlatilir
 * }
 * ```
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAccountRequest {

    /**
     * HESAP SAHIBININ ADI
     *
     * @NotBlank vs @NotNull vs @NotEmpty
     * ===================================
     *
     * @NotNull  : null olamaz, ama "" (bos string) olabilir
     *             null      -> HATA
     *             ""        -> GECERLI
     *             "   "     -> GECERLI
     *             "Ali"     -> GECERLI
     *
     * @NotEmpty : null ve "" olamaz, ama "   " (sadece bosluk) olabilir
     *             null      -> HATA
     *             ""        -> HATA
     *             "   "     -> GECERLI
     *             "Ali"     -> GECERLI
     *
     * @NotBlank : null, "" ve "   " olamaz (String icin en katisi)
     *             null      -> HATA
     *             ""        -> HATA
     *             "   "     -> HATA
     *             "Ali"     -> GECERLI
     *
     * String'ler icin genellikle @NotBlank kullanin!
     */
    @NotBlank(message = "Hesap sahibi adi bos olamaz")
    @Size(min = 2, max = 100, message = "Hesap sahibi adi 2-100 karakter arasinda olmalidir")
    private String holderName;

    /**
     * HESAP TURU
     *
     * @NotNull: Enum degerler icin kullanilir
     * Enum zaten bos string olamayacagi icin @NotBlank gerekmez
     */
    @NotNull(message = "Hesap turu secilmelidir")
    private AccountType accountType;

    /**
     * BASLANGIC BAKIYESI
     *
     * @DecimalMin / @DecimalMax: BigDecimal ve diger sayi tipleri icin
     *
     * inclusive = true  : Belirtilen deger dahil (>=)
     * inclusive = false : Belirtilen deger haric (>)
     *
     * @Min / @Max: int, long gibi tam sayi tipler icin
     * @Positive / @PositiveOrZero: Pozitif sayi kontrolu
     * @Negative / @NegativeOrZero: Negatif sayi kontrolu
     */
    @NotNull(message = "Baslangic bakiyesi belirtilmelidir")
    @DecimalMin(value = "0.0", inclusive = true, message = "Bakiye negatif olamaz")
    @DecimalMax(value = "999999999999.99", message = "Bakiye cok buyuk")
    private BigDecimal initialBalance;

    /**
     * CUSTOM VALIDATION ORNEGI
     *
     * Bazen built-in annotation'lar yetmez, kendi validasyonumuzu yazabiliriz:
     *
     * 1. Annotation olustur:
     * ```java
     * @Target({FIELD})
     * @Retention(RUNTIME)
     * @Constraint(validatedBy = TcknValidator.class)
     * public @interface ValidTckn {
     *     String message() default "Gecersiz TC Kimlik No";
     *     Class<?>[] groups() default {};
     *     Class<? extends Payload>[] payload() default {};
     * }
     * ```
     *
     * 2. Validator yaz:
     * ```java
     * public class TcknValidator implements ConstraintValidator<ValidTckn, String> {
     *     @Override
     *     public boolean isValid(String tckn, ConstraintValidatorContext context) {
     *         // TCKN algoritmasini kontrol et
     *         return tckn != null && tckn.matches("\\d{11}") && isValidTckn(tckn);
     *     }
     * }
     * ```
     *
     * 3. Kullan:
     * ```java
     * @ValidTckn
     * private String tckn;
     * ```
     */
}
