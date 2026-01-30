# ING Corporate Banking App - Hızlı Referans Kartı

## Servis Portları

| Servis | Port | URL |
|--------|------|-----|
| Discovery Service | 8761 | http://localhost:8761 |
| API Gateway | 8090 | http://localhost:8090 |
| Account Service | 8080 | http://localhost:8080/swagger-ui.html |
| Transaction Service | 8081 | http://localhost:8081/swagger-ui.html |
| Notification Service | 8082 | http://localhost:8082 |
| Analytics Service | 8084 | http://localhost:8084 |
| Frontend | 5173 | http://localhost:5173 |
| RabbitMQ Management | 15672 | http://localhost:15672 (guest/guest) |
| PostgreSQL | 5432 | localhost:5432 (inguser/ingpass123) |
| Kafka | 9092 | localhost:9092 |
| Zookeeper | 2181 | localhost:2181 |

## Hızlı Başlangıç Komutları

```bash
# Docker ile tüm sistemi başlat
docker-compose up -d

# Sadece infrastructure (RabbitMQ, Kafka, PostgreSQL)
docker-compose up -d rabbitmq kafka zookeeper postgresql

# Servislerin durumunu kontrol et
docker-compose ps

# Tüm logları izle
docker-compose logs -f

# Tek servis logunu izle
docker-compose logs -f account-service

# Sistemi durdur
docker-compose down

# Volume'larla birlikte temizle
docker-compose down -v
```

## Maven Komutları

```bash
# Compile
mvn clean compile

# Test çalıştır
mvn test

# Package (JAR oluştur)
mvn package -DskipTests

# Çalıştır (H2 profili)
mvn spring-boot:run -Dspring.profiles.active=h2

# Çalıştır (PostgreSQL profili)
mvn spring-boot:run -Dspring.profiles.active=postgres
```

## API Örnekleri (cURL)

### Hesap İşlemleri

```bash
# Tüm hesapları listele
curl http://localhost:8080/api/accounts

# ID ile hesap getir
curl http://localhost:8080/api/accounts/1

# Yeni hesap oluştur
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{
    "holderName": "Ahmet Yılmaz",
    "accountType": "CHECKING",
    "initialBalance": 1000
  }'

# Para yatır
curl -X POST "http://localhost:8080/api/accounts/1/deposit?amount=500"

# Para çek
curl -X POST "http://localhost:8080/api/accounts/1/withdraw?amount=200"

# Hesap sil
curl -X DELETE http://localhost:8080/api/accounts/1
```

### Transfer İşlemleri

```bash
# Para transferi
curl -X POST http://localhost:8081/api/transactions/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountId": 1,
    "toAccountId": 2,
    "amount": 250,
    "description": "Test transfer"
  }'

# Transfer geçmişi
curl http://localhost:8081/api/transactions/account/1
```

## Spring Profiles

| Profil | Veritabanı | Kullanım |
|--------|------------|----------|
| `h2` | H2 In-Memory | Development, Unit Test |
| `postgres` | PostgreSQL | Production-like |

```bash
# Profil seçimi
mvn spring-boot:run -Dspring.profiles.active=h2
mvn spring-boot:run -Dspring.profiles.active=postgres

# application.yml'de varsayılan
spring:
  profiles:
    active: h2
```

## Test Komutları

```bash
# Tüm testleri çalıştır
mvn test

# Belirli test sınıfını çalıştır
mvn test -Dtest=AccountServiceTest

# Belirli test metodunu çalıştır
mvn test -Dtest=AccountServiceTest#shouldCreateAccountSuccessfully

# Test coverage raporu (JaCoCo)
mvn test jacoco:report
```

## Önemli Dosya Konumları

```
corporate-banking-app/
├── backend/
│   ├── account-service/
│   │   ├── src/main/java/com/ing/accountservice/
│   │   │   ├── controller/AccountController.java
│   │   │   ├── service/AccountService.java
│   │   │   ├── repository/AccountRepository.java
│   │   │   └── entity/Account.java
│   │   └── src/main/resources/
│   │       ├── application.yml
│   │       ├── application-h2.yml
│   │       └── application-postgres.yml
│   ├── transaction-service/
│   ├── notification-service/
│   ├── analytics-service/
│   ├── discovery-service/
│   └── api-gateway/
├── frontend/
│   ├── src/
│   │   ├── App.jsx
│   │   └── pages/
│   └── vite.config.js
├── docker-compose.yml
├── Jenkinsfile
├── .github/workflows/ci-cd.yml
└── docs/
    ├── MANUAL_TR.md
    └── QUICK_REFERENCE.md
```

## Annotation Hızlı Referansı

### Spring Boot
| Annotation | Açıklama |
|------------|----------|
| `@SpringBootApplication` | Ana uygulama sınıfı |
| `@RestController` | REST API controller |
| `@Service` | İş mantığı sınıfı |
| `@Repository` | Veri erişim sınıfı |
| `@Autowired` | Dependency injection |
| `@Transactional` | Transaction yönetimi |

### Spring MVC
| Annotation | Açıklama |
|------------|----------|
| `@GetMapping` | HTTP GET |
| `@PostMapping` | HTTP POST |
| `@PutMapping` | HTTP PUT |
| `@DeleteMapping` | HTTP DELETE |
| `@PathVariable` | URL path parametresi |
| `@RequestParam` | Query parametresi |
| `@RequestBody` | Request body JSON |

### JPA/Hibernate
| Annotation | Açıklama |
|------------|----------|
| `@Entity` | Veritabanı tablosu |
| `@Table` | Tablo adı |
| `@Id` | Primary key |
| `@GeneratedValue` | Auto-increment |
| `@Column` | Sütun özellikleri |
| `@Enumerated` | Enum değer |

### Test
| Annotation | Açıklama |
|------------|----------|
| `@Test` | Test metodu |
| `@BeforeEach` | Her testten önce |
| `@Mock` | Mock nesne |
| `@InjectMocks` | Mock'ları enjekte et |
| `@WebMvcTest` | Controller testi |
| `@DataJpaTest` | Repository testi |

## RabbitMQ Yapılandırması

```
Exchange: banking.exchange (Direct)
    │
    └── Routing Key: transfer.completed
            │
            └── Queue: notification.queue
                    │
                    └── Consumer: NotificationService
```

## Kafka Yapılandırması

```
Topic: transaction-events
    │
    └── Partition 0, 1, 2
            │
            └── Consumer Group: analytics-group
                    │
                    └── Consumer: AnalyticsService
```

## Sorun Giderme

### Servis başlamıyor
```bash
# Port kullanımda mı?
lsof -i :8080

# Docker loglarını kontrol et
docker-compose logs account-service
```

### Eureka'ya kayıt olmuyormuş
```bash
# Eureka çalışıyor mu?
curl http://localhost:8761/eureka/apps
```

### RabbitMQ bağlanamıyor
```bash
# RabbitMQ çalışıyor mu?
docker-compose ps rabbitmq

# Management console'a bak
open http://localhost:15672
```

### Veritabanı bağlantı hatası
```bash
# H2 Console (H2 profili)
open http://localhost:8080/h2-console
# JDBC URL: jdbc:h2:mem:bankdb

# PostgreSQL container çalışıyor mu?
docker-compose ps postgresql
```

---

*Bu referans kartını yazdırarak veya ikinci monitörde açık tutarak hızlıca bilgilere erişebilirsiniz.*
