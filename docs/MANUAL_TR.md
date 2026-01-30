# ING Corporate Banking App - Proje Kılavuzu

**Hazırlayan:** [Adınız]
**Tarih:** 2026
**Versiyon:** 1.0.0

---

## İçindekiler

1. [Proje Genel Bakış](#1-proje-genel-bakış)
2. [Kullanılan Teknolojiler](#2-kullanılan-teknolojiler)
3. [Mimari Tasarım](#3-mimari-tasarım)
4. [Microservice'ler](#4-microserviceler)
5. [Message Queue Sistemleri](#5-message-queue-sistemleri)
6. [Veritabanı Yapısı](#6-veritabanı-yapısı)
7. [Unit Test ve TDD](#7-unit-test-ve-tdd)
8. [CI/CD Pipeline](#8-cicd-pipeline)
9. [Kurulum ve Çalıştırma](#9-kurulum-ve-çalıştırma)
10. [API Referansı](#10-api-referansı)

---

## 1. Proje Genel Bakış

### 1.1 Amaç

Bu proje, kurumsal bankacılık uygulamaları için bir örnek microservice mimarisi sunmaktadır. ING Bank iş ilanındaki teknik gereksinimleri karşılamak üzere tasarlanmıştır.

### 1.2 Kapsam

- Hesap yönetimi (Account Management)
- Para transferi işlemleri (Money Transfer)
- Bildirim sistemi (Notification)
- Analitik ve raporlama (Analytics)
- Service Discovery ve API Gateway

### 1.3 İş İlanı Gereksinimleri Karşılama

| Gereksinim | Durum | Açıklama |
|------------|-------|----------|
| Java 17 | ✅ | Spring Boot 3.2 ile kullanılıyor |
| Spring Boot | ✅ | Tüm servisler Spring Boot 3.2 |
| Maven | ✅ | Build aracı olarak kullanılıyor |
| Hibernate (JPA) | ✅ | Spring Data JPA ile ORM |
| RabbitMQ | ✅ | Bildirim sistemi için message broker |
| Kafka | ✅ | Event streaming ve audit log |
| CI/CD | ✅ | Jenkins + GitHub Actions |
| TDD | ✅ | JUnit 5 + Mockito testleri |
| Microservices | ✅ | 6 ayrı microservice |

---

## 2. Kullanılan Teknolojiler

### 2.1 Backend Teknolojileri

```
┌─────────────────────────────────────────────────────────────┐
│                    BACKEND STACK                             │
├─────────────────────────────────────────────────────────────┤
│  Java 17           │ Programlama Dili                       │
│  Spring Boot 3.2   │ Application Framework                  │
│  Spring Cloud      │ Microservice Araçları                  │
│  Spring Data JPA   │ ORM Framework (Hibernate)              │
│  Maven             │ Build & Dependency Management          │
│  Lombok            │ Boilerplate Kod Azaltma                │
│  SpringDoc         │ API Dokümantasyonu (Swagger)           │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 Spring Cloud Bileşenleri

| Bileşen | Versiyon | Kullanım Alanı |
|---------|----------|----------------|
| Eureka Server | 2023.0.0 | Service Discovery |
| Spring Cloud Gateway | 2023.0.0 | API Gateway |
| OpenFeign | 2023.0.0 | Declarative REST Client |

### 2.3 Message Brokers

```
┌──────────────────────────────────────────────────────────────┐
│                    MESSAGE BROKERS                            │
├───────────────────────┬──────────────────────────────────────┤
│  RabbitMQ             │  Bildirim gönderimi                  │
│  - AMQP protokolü     │  Fire-and-forget mesajlar           │
│  - Message routing    │  Consumer-driven                     │
├───────────────────────┼──────────────────────────────────────┤
│  Apache Kafka         │  Event streaming                     │
│  - Log-based          │  Audit trail & Analytics             │
│  - Replay özelliği    │  Kalıcı event kayıtları             │
└───────────────────────┴──────────────────────────────────────┘
```

### 2.4 Veritabanları

| Veritabanı | Profil | Kullanım |
|------------|--------|----------|
| H2 Database | `h2` | Development & Unit Test |
| PostgreSQL | `postgres` | Production-like ortam |

### 2.5 Frontend Teknolojileri

- **React 18**: Component tabanlı UI
- **Vite**: Modern build aracı
- **ReactMarkdown**: Markdown rendering
- **Axios**: HTTP client

### 2.6 DevOps Araçları

- **Docker & Docker Compose**: Container orchestration
- **Jenkins**: CI/CD Pipeline (on-premise)
- **GitHub Actions**: CI/CD Pipeline (cloud)

---

## 3. Mimari Tasarım

### 3.1 Microservice Mimarisi

```
                           ┌─────────────────┐
                           │    FRONTEND     │
                           │   (React/Vite)  │
                           │   Port: 5173    │
                           └────────┬────────┘
                                    │
                                    ▼
                           ┌─────────────────┐
                           │   API GATEWAY   │
                           │   Port: 8090    │
                           └────────┬────────┘
                                    │
              ┌─────────────────────┼─────────────────────┐
              │                     │                     │
              ▼                     ▼                     ▼
    ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
    │    ACCOUNT      │  │  TRANSACTION    │  │   ANALYTICS     │
    │    SERVICE      │  │    SERVICE      │  │    SERVICE      │
    │   Port: 8080    │  │   Port: 8081    │  │   Port: 8084    │
    └────────┬────────┘  └────────┬────────┘  └────────┬────────┘
             │                    │                     │
             │         ┌──────────┴──────────┐         │
             │         │                     │         │
             │         ▼                     ▼         │
             │  ┌─────────────┐    ┌─────────────┐    │
             │  │  RabbitMQ   │    │    KAFKA    │◄───┘
             │  │ Port: 5672  │    │ Port: 9092  │
             │  └──────┬──────┘    └─────────────┘
             │         │
             │         ▼
             │  ┌─────────────────┐
             │  │  NOTIFICATION   │
             │  │    SERVICE      │
             │  │   Port: 8082    │
             │  └─────────────────┘
             │
             └───────────────────────────────────────────────────┐
                                                                 │
                           ┌─────────────────┐                   │
                           │    EUREKA       │◄──────────────────┘
                           │  DISCOVERY      │   (Tüm servisler
                           │  Port: 8761     │    register olur)
                           └─────────────────┘
```

### 3.2 Katmanlı Mimari (Her Serviste)

```
┌─────────────────────────────────────────────────────────────┐
│                    CONTROLLER LAYER                          │
│  - REST API endpoint'leri                                    │
│  - Request validation                                        │
│  - HTTP response handling                                    │
├─────────────────────────────────────────────────────────────┤
│                     SERVICE LAYER                            │
│  - İş mantığı (Business Logic)                              │
│  - Transaction yönetimi                                      │
│  - Event publishing                                          │
├─────────────────────────────────────────────────────────────┤
│                   REPOSITORY LAYER                           │
│  - Veritabanı işlemleri                                      │
│  - JPA/Hibernate                                             │
│  - Query methods                                             │
├─────────────────────────────────────────────────────────────┤
│                     ENTITY LAYER                             │
│  - Domain model                                              │
│  - JPA Entities                                              │
│  - Validation                                                │
└─────────────────────────────────────────────────────────────┘
```

### 3.3 Event-Driven İletişim

```
SYNCHRONOUS (Feign Client):
┌────────────────┐     HTTP/REST    ┌────────────────┐
│  Transaction   │ ───────────────► │    Account     │
│    Service     │ ◄─────────────── │    Service     │
└────────────────┘                  └────────────────┘

ASYNCHRONOUS (Message Queue):
┌────────────────┐                  ┌────────────────┐
│  Transaction   │ ─── RabbitMQ ──► │  Notification  │
│    Service     │                  │    Service     │
└────────────────┘                  └────────────────┘

┌────────────────┐                  ┌────────────────┐
│  Transaction   │ ──── Kafka ────► │   Analytics    │
│    Service     │                  │    Service     │
└────────────────┘                  └────────────────┘
```

---

## 4. Microservice'ler

### 4.1 Discovery Service (Eureka Server)

**Port:** 8761
**Amaç:** Servis kaydı ve keşfi

```yaml
# application.yml
eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

**Özellikler:**
- Tüm servisler kendini Eureka'ya kaydeder
- Load balancing otomatik çalışır
- Health check ile sağlıksız servisler devre dışı

### 4.2 API Gateway

**Port:** 8090
**Amaç:** Tek giriş noktası, routing

```yaml
# Route tanımları
spring:
  cloud:
    gateway:
      routes:
        - id: account-service
          uri: lb://account-service
          predicates:
            - Path=/api/accounts/**
        - id: transaction-service
          uri: lb://transaction-service
          predicates:
            - Path=/api/transactions/**
```

**Özellikleri:**
- Request routing
- Load balancing (lb://)
- CORS handling
- Rate limiting (opsiyonel)

### 4.3 Account Service

**Port:** 8080
**Amaç:** Hesap yönetimi CRUD işlemleri

**Entity: Account**
```java
@Entity
public class Account {
    Long id;
    String accountNumber;    // TR + 16 karakter
    String holderName;
    BigDecimal balance;
    AccountType accountType; // CHECKING, SAVINGS
    AccountStatus status;    // ACTIVE, FROZEN, CLOSED
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
```

**API Endpoints:**
| Method | Endpoint | Açıklama |
|--------|----------|----------|
| GET | /api/accounts | Tüm hesapları listele |
| GET | /api/accounts/{id} | ID ile hesap getir |
| POST | /api/accounts | Yeni hesap oluştur |
| POST | /api/accounts/{id}/deposit | Para yatır |
| POST | /api/accounts/{id}/withdraw | Para çek |
| DELETE | /api/accounts/{id} | Hesap sil |

### 4.4 Transaction Service

**Port:** 8081
**Amaç:** Para transferi işlemleri

**Entity: Transaction**
```java
@Entity
public class Transaction {
    Long id;
    Long fromAccountId;
    Long toAccountId;
    BigDecimal amount;
    String description;
    TransactionStatus status; // PENDING, COMPLETED, FAILED
    LocalDateTime createdAt;
    LocalDateTime completedAt;
    String errorMessage;
}
```

**Transfer Akışı:**
1. Transaction kaydı oluştur (PENDING)
2. Kaynak hesaptan para çek (Feign → Account Service)
3. Hedef hesaba para yatır (Feign → Account Service)
4. Transaction'ı COMPLETED yap
5. RabbitMQ'ya bildirim event'i gönder
6. Kafka'ya audit event'i gönder

### 4.5 Notification Service

**Port:** 8082
**Amaç:** Bildirim gönderimi

**RabbitMQ Consumer:**
```java
@RabbitListener(queues = "notification.queue")
public void handleNotification(Map<String, Object> event) {
    String eventType = (String) event.get("eventType");
    // SMS/Email gönderimi simülasyonu
}
```

### 4.6 Analytics Service

**Port:** 8084
**Amaç:** Event analizi ve raporlama

**Kafka Consumer:**
```java
@KafkaListener(topics = "transaction-events", groupId = "analytics-group")
public void consume(ConsumerRecord<String, Object> record) {
    // Event işleme ve analiz
}
```

---

## 5. Message Queue Sistemleri

### 5.1 RabbitMQ

**Nedir?**
AMQP protokolü tabanlı message broker.

**Kullanım Senaryoları:**
- Bildirim gönderimi (SMS, Email)
- Asenkron task işleme
- Servisler arası loose coupling

**Exchange Türleri:**
| Tür | Açıklama | Örnek |
|-----|----------|-------|
| Direct | Exact routing key | `transfer.completed` |
| Fanout | Broadcast | Tüm queue'lara |
| Topic | Pattern matching | `transfer.*` |

**Bu Projede:**
```
Transaction Service → "banking.exchange" → notification.queue → Notification Service
```

### 5.2 Apache Kafka

**Nedir?**
Distributed event streaming platform.

**RabbitMQ vs Kafka:**
| Özellik | RabbitMQ | Kafka |
|---------|----------|-------|
| Model | Message Broker | Event Streaming |
| Mesaj | Teslimde silinir | Kalıcı (günlerce) |
| Throughput | ~10K msg/sn | ~1M msg/sn |
| Replay | Yok | Var (offset) |
| Kullanım | Bildirim, task | Log, audit, analytics |

**Bu Projede:**
```
Transaction Service → "transaction-events" topic → Analytics Service
```

**Neden İkisi Birden?**
- RabbitMQ: "Bildirim gönder" (fire-and-forget)
- Kafka: "Event'i kaydet" (audit trail)

---

## 6. Veritabanı Yapısı

### 6.1 JPA/Hibernate

**ORM Nedir?**
Object-Relational Mapping - Java nesneleri ile veritabanı tabloları arasında eşleme.

**Temel Annotasyonlar:**
```java
@Entity              // Bu sınıf bir tablo
@Table(name = "x")   // Tablo adı
@Id                  // Primary key
@GeneratedValue      // Auto-increment
@Column              // Sütun özellikleri
@Enumerated          // Enum değer sakla
```

### 6.2 Spring Profiles

**H2 Profili (Development):**
```yaml
# application-h2.yml
spring:
  datasource:
    url: jdbc:h2:mem:bankdb;MODE=PostgreSQL
  jpa:
    hibernate:
      ddl-auto: create-drop
```

**PostgreSQL Profili (Production):**
```yaml
# application-postgres.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ingbank
  jpa:
    hibernate:
      ddl-auto: validate
```

**Profil Seçimi:**
```bash
# H2 ile çalıştır
mvn spring-boot:run -Dspring.profiles.active=h2

# PostgreSQL ile çalıştır
mvn spring-boot:run -Dspring.profiles.active=postgres
```

### 6.3 Repository Pattern

```java
public interface AccountRepository extends JpaRepository<Account, Long> {
    // Spring Data JPA otomatik implementasyon oluşturur
    Optional<Account> findByAccountNumber(String number);
    List<Account> findByStatus(AccountStatus status);
    List<Account> findByHolderNameContainingIgnoreCase(String name);
}
```

---

## 7. Unit Test ve TDD

### 7.1 Test Piramidi

```
         /\
        /  \      E2E Tests (az, yavaş)
       /    \
      /──────\    Integration Tests (orta)
     /        \
    /──────────\  Unit Tests (çok, hızlı)
   ──────────────
```

### 7.2 Unit Test Araçları

| Araç | Kullanım |
|------|----------|
| JUnit 5 | Test framework |
| Mockito | Mocking framework |
| AssertJ | Fluent assertions |
| MockMvc | Controller testi |
| @DataJpaTest | Repository testi |

### 7.3 Test Yapısı (Given-When-Then)

```java
@Test
void shouldCreateAccountSuccessfully() {
    // GIVEN - Test verisi hazırla
    when(repository.save(any())).thenReturn(testAccount);

    // WHEN - Test edilen metodu çağır
    AccountDTO result = service.createAccount(request);

    // THEN - Sonuçları doğrula
    assertThat(result).isNotNull();
    assertThat(result.getHolderName()).isEqualTo("Test");
    verify(repository).save(any());
}
```

### 7.4 Test Sınıfları

| Sınıf | Tür | Açıklama |
|-------|-----|----------|
| AccountServiceTest | Unit | Service layer testi |
| AccountControllerTest | Unit | Controller testi (MockMvc) |
| AccountRepositoryIntegrationTest | Integration | JPA repository testi |
| TransactionServiceTest | Unit | Feign client mock ile |

### 7.5 Mocking

```java
@Mock
private AccountRepository repository;  // Sahte repository

@InjectMocks
private AccountService service;        // Test edilen sınıf

// Mock davranış tanımla
when(repository.findById(1L)).thenReturn(Optional.of(account));

// Çağrıldığını doğrula
verify(repository, times(1)).findById(1L);
```

---

## 8. CI/CD Pipeline

### 8.1 Jenkins Pipeline

**Aşamalar:**
1. **Checkout**: Kodu çek
2. **Build**: Maven compile
3. **Test**: Unit testler
4. **Code Analysis**: SonarQube (opsiyonel)
5. **Package**: JAR oluştur
6. **Docker Build**: Image oluştur
7. **Deploy Staging**: Staging ortamına deploy
8. **Deploy Production**: Manuel onay sonrası

### 8.2 GitHub Actions

**Workflow Tetikleyicileri:**
```yaml
on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main, develop]
```

**Job'lar:**
| Job | Açıklama |
|-----|----------|
| build | Compile & Test |
| code-quality | SonarQube analizi |
| docker | Image build & push |
| deploy-staging | Staging deploy |
| deploy-production | Production deploy (onay gerekli) |

### 8.3 CI/CD Best Practices

1. **Cache kullan** - Build süresi azalır
2. **Paralel job'lar** - Toplam süre azalır
3. **Environment secrets** - Hassas bilgiler kod'da olmasın
4. **Manuel onay** - Production deploy için
5. **Bildirimler** - Slack/Email entegrasyonu

---

## 9. Kurulum ve Çalıştırma

### 9.1 Gereksinimler

- Java 17+
- Maven 3.8+
- Docker & Docker Compose
- Node.js 18+ (Frontend için)

### 9.2 Docker ile Çalıştırma

```bash
# Tüm servisleri başlat
docker-compose up -d

# Servislerin durumunu kontrol et
docker-compose ps

# Logları izle
docker-compose logs -f account-service
```

### 9.3 Manuel Çalıştırma

```bash
# 1. Discovery Service
cd backend/discovery-service
mvn spring-boot:run

# 2. Account Service
cd backend/account-service
mvn spring-boot:run -Dspring.profiles.active=h2

# 3. Transaction Service
cd backend/transaction-service
mvn spring-boot:run

# 4. Frontend
cd frontend
npm install
npm run dev
```

### 9.4 Servis URL'leri

| Servis | URL |
|--------|-----|
| Frontend | http://localhost:5173 |
| Eureka Dashboard | http://localhost:8761 |
| Account Service | http://localhost:8080/swagger-ui.html |
| API Gateway | http://localhost:8090 |
| RabbitMQ Management | http://localhost:15672 |
| H2 Console | http://localhost:8080/h2-console |

---

## 10. API Referansı

### 10.1 Account API

#### Tüm Hesapları Listele
```http
GET /api/accounts
```

**Response:**
```json
[
  {
    "id": 1,
    "accountNumber": "TR1234567890123456",
    "holderName": "Ahmet Yılmaz",
    "balance": 1000.00,
    "accountType": "CHECKING",
    "status": "ACTIVE"
  }
]
```

#### Hesap Oluştur
```http
POST /api/accounts
Content-Type: application/json

{
  "holderName": "Mehmet Demir",
  "accountType": "SAVINGS",
  "initialBalance": 500.00
}
```

#### Para Yatır
```http
POST /api/accounts/1/deposit?amount=500
```

#### Para Çek
```http
POST /api/accounts/1/withdraw?amount=200
```

### 10.2 Transaction API

#### Para Transferi
```http
POST /api/transactions/transfer
Content-Type: application/json

{
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 250.00,
  "description": "Kira ödemesi"
}
```

**Response:**
```json
{
  "id": 1,
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 250.00,
  "status": "COMPLETED",
  "completedAt": "2026-01-30T14:30:00"
}
```

---

## Ek: Mülakat İpuçları

### Sık Sorulan Sorular

1. **Microservice vs Monolith farkı nedir?**
   - Monolith: Tek uygulama, kolay başlangıç, ölçekleme zor
   - Microservice: Bağımsız servisler, karmaşık, ölçekleme kolay

2. **RabbitMQ vs Kafka ne zaman kullanılır?**
   - RabbitMQ: Task queue, bildirim, fire-and-forget
   - Kafka: Event sourcing, audit, analytics, replay gerektiğinde

3. **Transaction nasıl yönetilir?**
   - Spring @Transactional
   - Distributed: SAGA pattern

4. **CI/CD neden önemli?**
   - Erken hata tespiti
   - Hızlı feedback
   - Tutarlı deployment

5. **TDD avantajları?**
   - Daha iyi tasarım
   - Daha az bug
   - Güvenli refactoring

---

**Bu döküman ile projenin tüm yönlerini kavrayabilir ve mülakatlarda detaylı açıklamalar yapabilirsiniz.**

---

*PDF'e Dönüştürmek İçin:*
- VS Code: "Markdown PDF" extension
- Online: markdown-to-pdf.com
- CLI: `pandoc MANUAL_TR.md -o MANUAL_TR.pdf`
