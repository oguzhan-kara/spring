package com.ing.accountservice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           ENTITY NEDIR?                                       ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Entity, veritabanindaki bir tabloyu temsil eden Java sinifidir.              ║
 * ║ JPA (Java Persistence API) ile veritabani islemleri yapariz.                 ║
 * ║ Hibernate, JPA'nin en populer implementasyonudur.                            ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * ENTITY - TABLO ESLESMESI
 * ========================
 *
 * Java Sinifi          <-->    Veritabani Tablosu
 * ─────────────────────────────────────────────────
 * Account sinifi       <-->    accounts tablosu
 * Her field            <-->    Bir kolon
 * Her instance         <-->    Bir satir (row)
 *
 * ORNEK:
 * Account nesnesi:                  accounts tablosu:
 * ┌────────────────────┐           ┌────┬────────────┬─────────┐
 * │ id = 1             │    <-->   │ id │ account_no │ balance │
 * │ accountNumber=123  │           ├────┼────────────┼─────────┤
 * │ balance = 1000     │           │ 1  │ 123        │ 1000    │
 * └────────────────────┘           └────┴────────────┴─────────┘
 */

/*
 * @Entity
 * ========
 * Bu sinifin bir JPA entity'si oldugunu belirtir.
 * Hibernate bu sinifi gorunce veritabaninda bir tablo olusturur.
 */
@Entity

/*
 * @Table
 * =======
 * Tablo adini ve ozelliklerini belirtir.
 * name: Veritabanindaki tablo adi
 * Eger @Table kullanilmazsa, sinif adi tablo adi olur.
 */
@Table(name = "accounts")

/*
 * LOMBOK ANNOTATIONS
 * ==================
 * Lombok, boilerplate kodu azaltan bir kutuphane.
 * Compile time'da getter, setter, constructor gibi metodlari otomatik olusturur.
 *
 * @Getter - Tum field'lar icin getter metodu olusturur
 *           Ornek: public Long getId() { return id; }
 *
 * @Setter - Tum field'lar icin setter metodu olusturur
 *           Ornek: public void setId(Long id) { this.id = id; }
 *
 * @NoArgsConstructor - Parametresiz constructor olusturur
 *           JPA icin ZORUNLU! Hibernate, reflection ile nesne olusturur.
 *
 * @AllArgsConstructor - Tum field'lari parametre alan constructor olusturur
 *
 * @Builder - Builder pattern implementasyonu olusturur
 *           Kullanim: Account.builder().accountNumber("123").balance(1000).build();
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {

    /**
     * PRIMARY KEY
     * ============
     * Her entity'nin benzersiz bir kimlik alani olmalidir.
     *
     * @Id - Bu field'in primary key oldugunu belirtir
     *
     * @GeneratedValue - Degerin otomatik uretilmesini saglar
     *    GenerationType.IDENTITY: Veritabani tarafindan auto-increment
     *    GenerationType.SEQUENCE: Veritabani sequence'i kullanir (Oracle icin ideal)
     *    GenerationType.AUTO: JPA provider karar verir
     *    GenerationType.TABLE: Ayri bir tablo kullanir (onerılmez)
     *
     * ORACLE ICIN NOT:
     * Oracle'da genellikle SEQUENCE kullanilir:
     * @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "account_seq")
     * @SequenceGenerator(name = "account_seq", sequenceName = "ACCOUNT_SEQ", allocationSize = 1)
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * @Column ANNOTATION'I
     * =====================
     * Kolon ozelliklerini belirtir:
     *
     * name: Veritabanindaki kolon adi
     *       Eger belirtilmezse, field adi kullanilir (camelCase -> snake_case)
     *       accountNumber -> account_number
     *
     * nullable: NULL deger kabul edilsin mi? (default: true)
     *           false = NOT NULL constraint
     *
     * unique: Benzersiz olsun mu? (UNIQUE constraint)
     *
     * length: VARCHAR uzunlugu (default: 255)
     *
     * precision/scale: BigDecimal icin (DECIMAL(precision, scale))
     */
    @Column(name = "account_number", nullable = false, unique = true, length = 20)
    private String accountNumber;

    /**
     * HESAP SAHIBININ ADI
     *
     * @Column olmadan da calisir, varsayilan ayarlar kullanilir.
     * Ama production kodda acikca belirtmek best practice'tir.
     */
    @Column(name = "holder_name", nullable = false, length = 100)
    private String holderName;

    /**
     * HESAP BAKIYESI
     *
     * ONEMLI: Para icin ASLA double/float kullanmayin!
     * BigDecimal kullanin, cunku:
     * - double'da yuvarlama hatalari olur (0.1 + 0.2 = 0.30000000000000004)
     * - BigDecimal hassas hesaplama yapar
     *
     * precision: Toplam basamak sayisi (15)
     * scale: Ondalik basamak sayisi (2)
     * Yani: 9999999999999.99 max deger
     */
    @Column(name = "balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal balance;

    /**
     * HESAP TURU
     *
     * @Enumerated: Enum degerlerinin nasil saklanacagini belirtir
     *
     * EnumType.STRING: Enum adini string olarak saklar ("CHECKING", "SAVINGS")
     *                  Okunabilir, enum sirasi degisse bile sorun olmaz
     *                  ONERILEN YONTEM!
     *
     * EnumType.ORDINAL: Enum sirasini sayi olarak saklar (0, 1, 2...)
     *                   Tehlikeli! Enum sirasi degisirse veriler bozulur
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private AccountType accountType;

    /**
     * HESAP DURUMU
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default  // Builder kullanildiginda varsayilan deger atasin
    private AccountStatus status = AccountStatus.ACTIVE;

    /**
     * OLUSTURMA TARIHI
     *
     * LocalDateTime: Java 8 ile gelen modern tarih/saat API'si
     * Eski Date sinifi yerine bunu kullanin!
     *
     * updatable = false: Bu kolon UPDATE sorgularinda guncellenmez
     * Olusturma tarihi bir kez set edilir ve degismez.
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * GUNCELLEME TARIHI
     *
     * Her guncelleme isleminde bu alan otomatik guncellenir.
     * @PreUpdate callback'i ile yapilir.
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * JPA LIFECYCLE CALLBACKS
     * ========================
     * Entity'nin yasam dongusu olaylarina mudahale edebiliriz.
     *
     * @PrePersist  - persist() oncesi (INSERT)
     * @PostPersist - persist() sonrasi
     * @PreUpdate   - merge() oncesi (UPDATE)
     * @PostUpdate  - merge() sonrasi
     * @PreRemove   - remove() oncesi (DELETE)
     * @PostRemove  - remove() sonrasi
     * @PostLoad    - find() sonrasi (SELECT)
     */

    /**
     * INSERT ONCESI CALISIR
     * Hesap olusturulurken createdAt otomatik set edilir.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * UPDATE ONCESI CALISIR
     * Her guncellemede updatedAt otomatik guncellenir.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * HESAP TURU ENUM'U
     *
     * Enum, sabit deger kumelerini temsil eder.
     * Magic string'ler yerine enum kullanmak:
     * - Type safety saglar (yanlis deger girilmez)
     * - IDE autocomplete calisir
     * - Refactoring kolaylasir
     */
    public enum AccountType {
        /** Vadesiz hesap - Gunluk islemler icin */
        CHECKING,
        /** Tasarruf hesabi - Faiz kazanmak icin */
        SAVINGS,
        /** Mevduat hesabi - Belirli sure icin */
        DEPOSIT,
        /** Kurumsal hesap - Sirketler icin */
        CORPORATE
    }

    /**
     * HESAP DURUMU ENUM'U
     */
    public enum AccountStatus {
        /** Aktif hesap - Normal islemler yapilabilir */
        ACTIVE,
        /** Pasif hesap - Islemler durdurulmus */
        INACTIVE,
        /** Kapali hesap - Kalici olarak kapatilmis */
        CLOSED,
        /** Donmus hesap - Yasal nedenlerle dondurulmus */
        FROZEN
    }
}
