package com.ing.accountservice.repository;

import com.ing.accountservice.entity.Account;
import com.ing.accountservice.entity.Account.AccountStatus;
import com.ing.accountservice.entity.Account.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           REPOSITORY PATTERN NEDIR?                           ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Repository, veri erisim katmanidir (Data Access Layer).                      ║
 * ║ Veritabani islemlerini soyutlayarak is mantigi katmanindan ayirir.           ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * SPRING DATA JPA
 * ===============
 *
 * Spring Data JPA, repository pattern'i cok kolaylastirir:
 * - Sadece interface tanimlariz, implementation Spring tarafindan olusturulur
 * - CRUD operasyonlari hazir gelir
 * - Metod adina gore otomatik query olusturur
 *
 * JpaRepository HIYERARSISI
 * =========================
 *
 * Repository (marker interface)
 *      ↓
 * CrudRepository (save, findById, delete, ...)
 *      ↓
 * PagingAndSortingRepository (findAll(Pageable), findAll(Sort))
 *      ↓
 * JpaRepository (flush, saveAndFlush, deleteInBatch, ...)
 *
 * JpaRepository<Account, Long>
 * - Account: Entity tipi
 * - Long: Primary key tipi (id field'inin tipi)
 *
 * HAZIR GELEN METODLAR
 * ====================
 *
 * save(entity)           - Kaydet veya guncelle
 * findById(id)           - ID ile bul (Optional doner)
 * findAll()              - Tumunu getir
 * findAll(Pageable)      - Sayfalama ile getir
 * findAll(Sort)          - Siralanmis getir
 * count()                - Toplam kayit sayisi
 * deleteById(id)         - ID ile sil
 * delete(entity)         - Entity'yi sil
 * existsById(id)         - Var mi kontrol et
 */
@Repository  // Bu annotation opsiyonel (JpaRepository zaten @Repository icerir)
             // Ama okunabilirlik icin eklemek iyi pratiktir
public interface AccountRepository extends JpaRepository<Account, Long> {

    /**
     * ╔══════════════════════════════════════════════════════════════════════════╗
     * ║                      QUERY METHOD (DERIVED QUERY)                         ║
     * ╠══════════════════════════════════════════════════════════════════════════╣
     * ║ Spring Data JPA, metod adindan otomatik SQL/JPQL olusturur.              ║
     * ║ Bu ozellige "Derived Query" veya "Query Method" denir.                   ║
     * ╚══════════════════════════════════════════════════════════════════════════╝
     *
     * METOD ADLAMA KURALLARI
     * ======================
     *
     * find...By...    : SELECT sorgusu
     * count...By...   : COUNT sorgusu
     * delete...By...  : DELETE sorgusu
     * exists...By...  : EXISTS kontrolu
     *
     * OPERATORLER
     * ===========
     *
     * And          : findByNameAndAge(name, age)     -> WHERE name=? AND age=?
     * Or           : findByNameOrAge(name, age)      -> WHERE name=? OR age=?
     * Is, Equals   : findByName(name)                -> WHERE name=?
     * Between      : findByAgeBetween(min, max)      -> WHERE age BETWEEN ? AND ?
     * LessThan     : findByAgeLessThan(age)          -> WHERE age < ?
     * GreaterThan  : findByAgeGreaterThan(age)       -> WHERE age > ?
     * Like         : findByNameLike(pattern)         -> WHERE name LIKE ?
     * Containing   : findByNameContaining(str)       -> WHERE name LIKE %?%
     * StartingWith : findByNameStartingWith(str)     -> WHERE name LIKE ?%
     * EndingWith   : findByNameEndingWith(str)       -> WHERE name LIKE %?
     * IsNull       : findByNameIsNull()              -> WHERE name IS NULL
     * IsNotNull    : findByNameIsNotNull()           -> WHERE name IS NOT NULL
     * OrderBy      : findByAgeOrderByNameDesc()      -> ORDER BY name DESC
     * Not          : findByNameNot(name)             -> WHERE name <> ?
     * In           : findByAgeIn(Collection)         -> WHERE age IN (?, ?, ?)
     * True/False   : findByActiveTrue()              -> WHERE active = true
     */

    /**
     * Hesap numarasina gore bul
     *
     * Olusturulan SQL:
     * SELECT * FROM accounts WHERE account_number = ?
     *
     * Optional kullanimi ONEMLI!
     * - null yerine Optional.empty() doner
     * - NullPointerException'dan korur
     * - Daha okunabilir kod saglar
     */
    Optional<Account> findByAccountNumber(String accountNumber);

    /**
     * Hesap numarasinin var olup olmadigini kontrol et
     *
     * Olusturulan SQL:
     * SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END
     * FROM accounts WHERE account_number = ?
     *
     * findByAccountNumber().isPresent() yerine bunu kullanin,
     * cunku veritabanindan tum veriyi cekmez, sadece sayar.
     */
    boolean existsByAccountNumber(String accountNumber);

    /**
     * Hesap sahibi adina gore ara (LIKE sorgusu)
     *
     * Olusturulan SQL:
     * SELECT * FROM accounts WHERE holder_name LIKE '%?%'
     *
     * Containing = LIKE %...%
     * IgnoreCase = case-insensitive arama
     */
    List<Account> findByHolderNameContainingIgnoreCase(String holderName);

    /**
     * Hesap turune gore listele
     *
     * Olusturulan SQL:
     * SELECT * FROM accounts WHERE account_type = ?
     */
    List<Account> findByAccountType(AccountType accountType);

    /**
     * Hesap durumuna gore listele
     *
     * Olusturulan SQL:
     * SELECT * FROM accounts WHERE status = ?
     */
    List<Account> findByStatus(AccountStatus status);

    /**
     * Belirli bir bakiyenin ustundeki hesaplari getir
     *
     * Olusturulan SQL:
     * SELECT * FROM accounts WHERE balance > ?
     */
    List<Account> findByBalanceGreaterThan(BigDecimal balance);

    /**
     * Belirli bakiye araligindaki hesaplari getir
     *
     * Olusturulan SQL:
     * SELECT * FROM accounts WHERE balance BETWEEN ? AND ?
     */
    List<Account> findByBalanceBetween(BigDecimal min, BigDecimal max);

    /**
     * Hesap turu ve durumuna gore filtrele (AND)
     *
     * Olusturulan SQL:
     * SELECT * FROM accounts WHERE account_type = ? AND status = ?
     */
    List<Account> findByAccountTypeAndStatus(AccountType type, AccountStatus status);

    /**
     * ╔══════════════════════════════════════════════════════════════════════════╗
     * ║                           @Query ANNOTATION                               ║
     * ╠══════════════════════════════════════════════════════════════════════════╣
     * ║ Karmasik sorgular icin JPQL veya native SQL yazabiliriz.                 ║
     * ╚══════════════════════════════════════════════════════════════════════════╝
     *
     * JPQL vs Native SQL
     * ==================
     *
     * JPQL (Java Persistence Query Language):
     * - Entity ve field adlari kullanilir (tablo/kolon degil)
     * - Veritabani bagimsiz
     * - @Query("SELECT a FROM Account a WHERE a.status = :status")
     *
     * Native SQL:
     * - Direkt SQL yazilir
     * - Veritabanina ozel ozellikler kullanilabilir
     * - @Query(value = "SELECT * FROM accounts WHERE status = :status", nativeQuery = true)
     */

    /**
     * JPQL ile custom sorgu
     *
     * @param status Hesap durumu
     * @return Toplam bakiye
     *
     * JPQL NOTLARI:
     * - "Account" entity adi (tablo adi degil)
     * - "a.balance", "a.status" field adlari (kolon adi degil)
     * - :status named parameter (:paramAdi)
     * - ?1 positional parameter da kullanilabilir
     */
    @Query("SELECT SUM(a.balance) FROM Account a WHERE a.status = :status")
    BigDecimal getTotalBalanceByStatus(@Param("status") AccountStatus status);

    /**
     * Native SQL ornegi
     *
     * nativeQuery = true: Direkt SQL kullan
     *
     * Native SQL ne zaman kullanilir?
     * - Veritabanina ozel fonksiyonlar (Oracle: ROWNUM, SQL Server: TOP)
     * - Performans kritik sorgular
     * - Karmasik JOIN'ler
     */
    @Query(value = "SELECT * FROM accounts WHERE balance > :minBalance ORDER BY balance DESC LIMIT 10",
           nativeQuery = true)
    List<Account> findTop10ByBalanceGreaterThan(@Param("minBalance") BigDecimal minBalance);

    /**
     * Hesap turune gore sayim
     */
    long countByAccountType(AccountType accountType);

    /**
     * Duruma gore sayim
     */
    long countByStatus(AccountStatus status);
}
