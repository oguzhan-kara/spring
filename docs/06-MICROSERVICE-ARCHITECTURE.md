# Microservice Mimarisi

## Microservice Nedir?

Microservice, buyuk bir uygulamayi kucuk, bagimsiz servislere bolme yaklasimidir.
Her servis:
- Tek bir is yapar (Single Responsibility)
- Bagimsiz deploy edilebilir
- Kendi veritabanina sahip olabilir
- Farkli teknolojilerle yazilabilir

## Monolithic vs Microservice

```
MONOLITHIC                          MICROSERVICE
┌─────────────────────┐             ┌─────────┐ ┌─────────┐ ┌─────────┐
│                     │             │ Account │ │  Trans  │ │ Notif   │
│   Tek Buyuk         │             │ Service │ │ Service │ │ Service │
│   Uygulama          │     vs      └────┬────┘ └────┬────┘ └────┬────┘
│                     │                  │           │           │
│  - Account          │                  ▼           ▼           ▼
│  - Transaction      │             ┌─────────┐ ┌─────────┐ ┌─────────┐
│  - Notification     │             │   DB1   │ │   DB2   │ │ RabbitMQ│
│                     │             └─────────┘ └─────────┘ └─────────┘
└─────────────────────┘
```

## Microservice Avantajlari

1. **Bagimsiz Deployment**
   - Bir servisi guncellerken diger servisler etkilenmez
   - Daha hizli release dongusu

2. **Teknoloji Ozgurlugu**
   - Her servis farkli dil/framework kullanabilir
   - En uygun aracikullanma ozgurlugu

3. **Olceklenebilirlik (Scalability)**
   - Sadece yogun kullanilan servisi olceklendirebilirsin
   - Kaynak optimizasyonu

4. **Hata Izolasyonu**
   - Bir servis cokerse diger servisler calismaya devam eder
   - Sistem genelinde daha yuksek availability

## Microservice Dezavantajlari

1. **Karmasiklik**
   - Dagitik sistem yonetimi zor
   - Network gecikmeleri
   - Debugging zorlasiyor

2. **Veri Tutarliligi**
   - Distributed transaction yonetimi
   - Eventual consistency

3. **Operasyonel Yuk**
   - Cok sayida servis deploy/monitor edilmeli
   - DevOps olgunlugu gerektirir

---

## Projemizin Microservice Mimarisi

```
                                    ┌─────────────────────────────┐
                                    │      EUREKA SERVER          │
                                    │    (Service Discovery)      │
                                    │       Port: 8761            │
                                    └──────────────┬──────────────┘
                                                   │
                                                   │ Register/Discover
                                                   │
┌──────────┐                       ┌───────────────▼───────────────┐
│  React   │ ───── HTTP ────────▶  │       API GATEWAY             │
│ Frontend │                       │   (Spring Cloud Gateway)      │
│Port:5173 │ ◀──── Response ─────  │       Port: 8090              │
└──────────┘                       └───────────────┬───────────────┘
                                                   │
                      ┌────────────────────────────┼────────────────────────────┐
                      │                            │                            │
                      ▼                            ▼                            ▼
             ┌─────────────────┐         ┌─────────────────┐         ┌─────────────────┐
             │ ACCOUNT SERVICE │         │TRANSACTION SERV │         │NOTIFICATION SERV│
             │   Port: 8080    │         │   Port: 8081    │         │   Port: 8082    │
             └────────┬────────┘         └────────┬────────┘         └────────┬────────┘
                      │                           │                           │
                      ▼                           │                           ▼
             ┌─────────────────┐                  │                  ┌─────────────────┐
             │   H2 Database   │                  │                  │    RabbitMQ     │
             └─────────────────┘                  │                  │   Port: 5672    │
                      ▲                           │                  └─────────────────┘
                      │                           │
                      └───────────────────────────┘
                            (Feign Client ile iletisim)
```

---

## Servisler ve Gorevleri

### 1. Eureka Server (Service Discovery)
**Port: 8761**

Servislerin birbirini bulmasi icin merkezi kayit noktasi.

```
Neden Gerekli?
- Servisler dinamik IP/port alabilir (ozellikle cloud'da)
- Hardcoded URL yerine servis adi ile iletisim
- Load balancing icin birden fazla instance

Nasil Calisir?
1. Servis basladiginda Eureka'ya kaydolur
2. Diger servisler Eureka'dan adres ogrinir
3. Heartbeat ile servis sagligi takip edilir
```

### 2. API Gateway
**Port: 8090**

Tum isteklerin gectigi tek giris noktasi.

```
Gorevleri:
- Routing: /accounts/* -> Account Service
- Load Balancing: Istekleri dagitin
- Authentication: Token kontrolu
- Rate Limiting: Istek sinirlandirma
- Logging: Merkezi loglama

Frontend sadece API Gateway'i bilir,
diger servislerin varligindan habersizdir.
```

### 3. Account Service
**Port: 8080**

Hesap yonetimi islemleri.

```
- Hesap olusturma
- Hesap sorgulama
- Para yatirma/cekme
- Hesap durumu guncelleme
```

### 4. Transaction Service
**Port: 8081**

Para transferi islemleri.

```
- Hesaplar arasi transfer
- Islem gecmisi
- Feign Client ile Account Service'e baglanir
```

### 5. Notification Service
**Port: 8082**

Asenkron bildirim islemleri.

```
- RabbitMQ'dan mesaj dinler
- Email/SMS bildirimi gonderir (simule)
- Event-driven architecture ornegi
```

---

## Servisler Arasi Iletisim

### 1. Senkron Iletisim (REST/Feign)

```java
// Transaction Service -> Account Service
@FeignClient(name = "account-service")
public interface AccountClient {
    @GetMapping("/api/accounts/{id}")
    AccountDTO getAccount(@PathVariable Long id);

    @PostMapping("/api/accounts/{id}/withdraw")
    AccountDTO withdraw(@PathVariable Long id, @RequestParam BigDecimal amount);
}
```

### 2. Asenkron Iletisim (RabbitMQ)

```java
// Account Service - Mesaj gonder
rabbitTemplate.convertAndSend("account.exchange", "account.created", event);

// Notification Service - Mesaj dinle
@RabbitListener(queues = "notification.queue")
public void handleNotification(AccountEvent event) {
    // Bildirim gonder
}
```

---

## Spring Cloud Bileşenleri

| Bileşen | Aciklama |
|---------|----------|
| Eureka | Service Discovery |
| Gateway | API Gateway |
| OpenFeign | Declarative REST Client |
| Config Server | Merkezi konfigürasyon (opsiyonel) |
| Sleuth/Zipkin | Distributed tracing (opsiyonel) |
| Resilience4j | Circuit breaker (opsiyonel) |

---

## Calistirma Sirasi

```bash
# 1. RabbitMQ (Docker)
docker-compose up -d rabbitmq

# 2. Eureka Server (ilk baslamali!)
cd discovery-service && mvn spring-boot:run

# 3. Diger servisler (sirasi onemli degil)
cd account-service && mvn spring-boot:run
cd transaction-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run

# 4. API Gateway (en son)
cd api-gateway && mvn spring-boot:run

# 5. Frontend
cd frontend && npm run dev
```

---

## Port Tablosu

| Servis | Port | Aciklama |
|--------|------|----------|
| Eureka Dashboard | 8761 | http://localhost:8761 |
| API Gateway | 8090 | http://localhost:8090 |
| Account Service | 8080 | http://localhost:8080 |
| Transaction Service | 8081 | http://localhost:8081 |
| Notification Service | 8082 | http://localhost:8082 |
| RabbitMQ | 5672 | AMQP protokolu |
| RabbitMQ Management | 15672 | http://localhost:15672 |
| React Frontend | 5173 | http://localhost:5173 |
