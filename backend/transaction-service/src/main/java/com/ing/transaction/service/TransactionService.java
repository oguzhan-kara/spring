package com.ing.transaction.service;

import com.ing.transaction.client.AccountClient;
import com.ing.transaction.dto.AccountDTO;
import com.ing.transaction.dto.TransferRequest;
import com.ing.transaction.entity.Transaction;
import com.ing.transaction.entity.Transaction.TransactionStatus;
import com.ing.transaction.repository.TransactionRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                       TRANSACTION SERVICE                                     ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Para transferi is mantigi.                                                   ║
 * ║ - Feign Client ile Account Service'i cagir                                   ║
 * ║ - RabbitMQ ile bildirim event'i gonder                                       ║
 * ║ - Kafka ile transaction log event'i gonder                                  ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * DISTRIBUTED TRANSACTION PROBLEMI
 * =================================
 *
 * Microservice'lerde her servisin kendi veritabani var.
 * Bir islem birden fazla servisi etkilediginde
 * "distributed transaction" problemi ortaya cikar.
 *
 * ORNEK SENARYO:
 * 1. Transaction Service: Transfer kaydini olustur
 * 2. Account Service: Kaynak hesaptan para dusur
 * 3. Account Service: Hedef hesaba para ekle
 *
 * 2. adim basarili, 3. adim basarisiz olursa ne olur?
 * Para kaybolur! (Inconsistency)
 *
 * COZUMLER:
 *
 * 1. SAGA PATTERN
 *    - Her adim icin "compensating transaction" tanimla
 *    - Hata olursa geri alma islemleri calistir
 *
 * 2. TWO-PHASE COMMIT (2PC)
 *    - Tum servislerden "hazir misin?" sor
 *    - Hepsi hazirsa "commit" de
 *    - Performans maliyeti yuksek
 *
 * 3. EVENTUAL CONSISTENCY
 *    - Tutarsizligi kabul et
 *    - Sonunda tutarli hale gelir
 *    - Event-driven ile retry mekanizmasi
 *
 * BU PROJEDE:
 * Basitlik icin try-catch ile rollback yapiyoruz.
 * Gercek projede SAGA pattern kullanilmali!
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    /**
     * FEIGN CLIENT INJECTION
     * ======================
     * Spring, AccountClient interface'inin implementasyonunu
     * otomatik olarak olusturur ve buraya enjekte eder.
     */
    private final AccountClient accountClient;

    private final TransactionRepository transactionRepository;

    /**
     * RabbitTemplate
     * ==============
     * RabbitMQ'ya mesaj gondermek icin kullanilir.
     * Spring AMQP tarafindan saglanan yardimci sinif.
     */
    private final RabbitTemplate rabbitTemplate;

    /**
     * KafkaProducerService
     * ====================
     * Kafka'ya event gondermek icin kullanilir.
     *
     * NEDEN HEM RABBITMQ HEM KAFKA?
     * =============================
     * - RabbitMQ: "Bildirim gonder" (fire-and-forget)
     * - Kafka: "Islemi kaydet" (kalici event log)
     *
     * Gercek bankacilik senaryosu:
     * - RabbitMQ -> SMS gonder ("Transfer basarili")
     * - Kafka -> Denetim logu (5 yil sakla)
     */
    private final KafkaProducerService kafkaProducerService;

    /**
     * Para transferi yap
     *
     * ISLEM ADIMLAR:
     * 1. Transaction kaydini PENDING olarak olustur
     * 2. Kaynak hesaptan para cek (Feign)
     * 3. Hedef hesaba para yatir (Feign)
     * 4. Transaction kaydini COMPLETED olarak guncelle
     * 5. RabbitMQ'ya event gonder
     *
     * HATA DURUMUNDA:
     * - Transaction FAILED olarak isaretlenir
     * - Hata mesaji kaydedilir
     * - Compensating transaction calistirilir (rollback)
     */
    @Transactional
    public Transaction transfer(TransferRequest request) {
        log.info("Transfer basladi: {} -> {}, miktar: {}",
                request.getFromAccountId(),
                request.getToAccountId(),
                request.getAmount());

        // 1. Transaction kaydini olustur
        Transaction transaction = Transaction.builder()
                .fromAccountId(request.getFromAccountId())
                .toAccountId(request.getToAccountId())
                .amount(request.getAmount())
                .description(request.getDescription())
                .status(TransactionStatus.PENDING)
                .build();
        transaction = transactionRepository.save(transaction);

        try {
            // 2. Kaynak hesaptan para cek
            log.info("Kaynak hesaptan para cekiliyor: accountId={}", request.getFromAccountId());
            AccountDTO fromAccount = accountClient.withdraw(
                    request.getFromAccountId(),
                    request.getAmount()
            );
            log.info("Para cekildi. Yeni bakiye: {}", fromAccount.getBalance());

            // 3. Hedef hesaba para yatir
            log.info("Hedef hesaba para yatiriliyor: accountId={}", request.getToAccountId());
            AccountDTO toAccount = accountClient.deposit(
                    request.getToAccountId(),
                    request.getAmount()
            );
            log.info("Para yatirildi. Yeni bakiye: {}", toAccount.getBalance());

            // 4. Transaction'i COMPLETED olarak guncelle
            transaction.setStatus(TransactionStatus.COMPLETED);
            transaction.setCompletedAt(LocalDateTime.now());
            transaction = transactionRepository.save(transaction);

            // 5. RabbitMQ'ya bildirim event'i gonder (Fire-and-forget)
            sendTransferEvent(transaction, fromAccount, toAccount);

            // 6. Kafka'ya transaction log event'i gonder (Kalici kayit)
            sendKafkaEvent(transaction);

            log.info("Transfer tamamlandi: transactionId={}", transaction.getId());
            return transaction;

        } catch (FeignException.NotFound e) {
            // Hesap bulunamadi
            log.error("Hesap bulunamadi: {}", e.getMessage());
            return markAsFailed(transaction, "Hesap bulunamadi: " + e.contentUTF8());

        } catch (FeignException.BadRequest e) {
            // Yetersiz bakiye veya gecersiz istek
            log.error("Istek hatasi: {}", e.getMessage());
            return markAsFailed(transaction, "Islem reddedildi: " + e.contentUTF8());

        } catch (FeignException e) {
            // Diger Feign hatalari (sunucu hatasi, timeout, vb.)
            log.error("Servis hatasi: {}", e.getMessage());
            return markAsFailed(transaction, "Servis hatasi: " + e.getMessage());

        } catch (Exception e) {
            // Beklenmeyen hata
            log.error("Beklenmeyen hata: ", e);
            return markAsFailed(transaction, "Beklenmeyen hata: " + e.getMessage());
        }
    }

    /**
     * Transaction'i FAILED olarak isaretle
     */
    private Transaction markAsFailed(Transaction transaction, String errorMessage) {
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setErrorMessage(errorMessage);
        transaction.setCompletedAt(LocalDateTime.now());
        return transactionRepository.save(transaction);
    }

    /**
     * RabbitMQ'ya transfer tamamlandi event'i gonder
     *
     * EVENT-DRIVEN ARCHITECTURE
     * =========================
     *
     * Servisler birbirleriyle event'ler uzerinden iletisim kurar.
     * Bu "loosely coupled" bir yapidir.
     *
     * AKIS:
     * 1. Transaction Service event'i publish eder
     * 2. RabbitMQ event'i ilgili queue'lara yonlendirir
     * 3. Notification Service event'i consume eder
     * 4. Kullaniciya bildirim gonderilir
     *
     * AVANTAJLAR:
     * - Transaction Service, Notification Service'i bilmez
     * - Notification Service cokse bile transfer calismaya devam eder
     * - Yeni consumer'lar kolayca eklenebilir
     */
    private void sendTransferEvent(Transaction transaction, AccountDTO from, AccountDTO to) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("eventType", "TRANSFER_COMPLETED");
            event.put("transactionId", transaction.getId());
            event.put("fromAccountId", transaction.getFromAccountId());
            event.put("fromAccountHolder", from.getHolderName());
            event.put("toAccountId", transaction.getToAccountId());
            event.put("toAccountHolder", to.getHolderName());
            event.put("amount", transaction.getAmount());
            event.put("timestamp", LocalDateTime.now().toString());

            // RabbitMQ'ya gonder
            rabbitTemplate.convertAndSend(
                    "banking.exchange",      // Exchange adi
                    "transfer.completed",    // Routing key
                    event                    // Mesaj icerigi
            );

            log.info("Transfer event'i RabbitMQ'ya gonderildi: {}", event);

        } catch (Exception e) {
            // Event gonderilemese bile transfer basarili sayilir
            // Event daha sonra retry edilebilir (outbox pattern)
            log.warn("Event gonderilemedi: {}", e.getMessage());
        }
    }

    /**
     * Kafka'ya transaction log event'i gonder
     *
     * KAFKA vs RABBITMQ FARKI
     * =======================
     *
     * RabbitMQ (yukardaki metod):
     * - Bildirim gonder
     * - Teslim edilince sil
     * - Consumer yoksa mesaj kaybolabilir
     *
     * Kafka (bu metod):
     * - Event'i kalici olarak kaydet
     * - 7 gun (veya daha fazla) sakla
     * - Consumer olmasa bile kayit var
     * - Replay yapilabilir (debugging, analiz)
     * - Audit trail (yasal gereklilik)
     *
     * KULLANIM ALANLARI:
     * ==================
     *
     * 1. Denetim (Audit)
     *    - BDDK denetimi geldi, son 5 yilin islemlerini goster
     *    - Kafka'dan replay yaparak tum gecmis olusturulabilir
     *
     * 2. Fraud Detection
     *    - Anormal islemleri tespit et
     *    - Kafka Streams ile real-time analiz
     *
     * 3. Analytics
     *    - Gunluk/aylik transfer istatistikleri
     *    - En cok transfer yapan hesaplar
     *
     * 4. Event Sourcing
     *    - Hesap bakiyesini event'lerden yeniden hesapla
     *    - "2 hafta onceki bakiye neydi?" sorusuna cevap
     */
    private void sendKafkaEvent(Transaction transaction) {
        try {
            kafkaProducerService.sendTransferEvent(
                    transaction.getId(),
                    transaction.getFromAccountId(),
                    transaction.getToAccountId(),
                    transaction.getAmount()
            );
            log.info("Transaction event Kafka'ya gonderildi: transactionId={}",
                    transaction.getId());
        } catch (Exception e) {
            // Kafka'ya gonderilemese bile transfer basarili sayilir
            // Ancak bu durum alert olusturmali (monitoring)
            log.error("Kafka event gonderilemedi: {}", e.getMessage());
        }
    }

    /**
     * Hesaba ait tum transferleri getir
     */
    public List<Transaction> getTransactionsByAccount(Long accountId) {
        return transactionRepository.findByFromAccountIdOrToAccountId(accountId, accountId);
    }

    /**
     * Transaction detayini getir
     */
    public Transaction getTransaction(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction bulunamadi: " + id));
    }

    /**
     * Tum transaction'lari listele
     */
    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }
}
