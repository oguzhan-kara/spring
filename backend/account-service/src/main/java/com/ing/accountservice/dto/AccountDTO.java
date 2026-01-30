package com.ing.accountservice.dto;

import com.ing.accountservice.entity.Account.AccountStatus;
import com.ing.accountservice.entity.Account.AccountType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           DTO (DATA TRANSFER OBJECT) NEDIR?                   ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ DTO, katmanlar arasi veri tasimak icin kullanilan nesnelerdir.               ║
 * ║ Entity'lerden farkli olarak veritabani ile dogrudan iliskileri yoktur.       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * NEDEN DTO KULLANIRIZ?
 * =====================
 *
 * 1. GUVENLIK (Security)
 *    - Entity'deki hassas alanlari disariya acmamak icin
 *    - Ornek: User entity'sindeki password alani response'da olmamali
 *
 * 2. PERFORMANS
 *    - Sadece gerekli alanlari tasiyarak bant genisligi tasarrufu
 *    - Lazy loading sorunlarindan kacinma
 *
 * 3. ESNEKLIK
 *    - API ve veritabani yapisini birbirinden bagimsiz tutma
 *    - Entity degisse bile API ayni kalabilir (backward compatibility)
 *
 * 4. VALIDASYON
 *    - Farkli islemler icin farkli validasyon kurallari
 *    - CreateAccountDTO vs UpdateAccountDTO
 *
 * DTO vs ENTITY
 * =============
 *
 * Entity (Account):                    DTO (AccountDTO):
 * ┌────────────────────────┐          ┌────────────────────────┐
 * │ - JPA annotations      │          │ - Validation annot.    │
 * │ - Veritabani iliskili  │          │ - API ile iliskili     │
 * │ - Tum alanlar          │          │ - Secili alanlar       │
 * │ - Lazy loading sorunlu │          │ - Serializable         │
 * └────────────────────────┘          └────────────────────────┘
 *
 * VERI AKISI
 * ==========
 *
 * Client Request --> Controller --> DTO --> Service --> Entity --> Repository --> DB
 *                                                                                  |
 * Client Response <-- Controller <-- DTO <-- Service <-- Entity <-- Repository <--┘
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountDTO {

    /**
     * Hesap ID'si
     * Response'da doner, request'te null olabilir (yeni kayit icin)
     */
    private Long id;

    /**
     * Hesap numarasi
     */
    private String accountNumber;

    /**
     * Hesap sahibinin adi
     */
    private String holderName;

    /**
     * Hesap bakiyesi
     */
    private BigDecimal balance;

    /**
     * Hesap turu (CHECKING, SAVINGS, DEPOSIT, CORPORATE)
     */
    private AccountType accountType;

    /**
     * Hesap durumu (ACTIVE, INACTIVE, CLOSED, FROZEN)
     */
    private AccountStatus status;

    /**
     * Olusturma tarihi
     */
    private LocalDateTime createdAt;

    /**
     * Son guncelleme tarihi
     */
    private LocalDateTime updatedAt;
}
