# Corporate Banking App - Egitici Proje

## Bu Proje Ne Icin?

Bu proje, ING Bank Software Developer pozisyonu icin gerekli tum teknolojileri
ogrenebilecegin kapsamli bir egitim materyalidir.

---

## Ogrenecegimiz Teknolojiler

### 1. Java 17
- Record classes
- Switch expressions
- Text blocks
- Pattern matching

### 2. Spring Boot 3.x
- Auto-configuration nasil calisir?
- Dependency Injection (DI) nedir?
- Inversion of Control (IoC) nedir?
- Bean lifecycle

### 3. Spring Data JPA / Hibernate
- Entity nedir?
- Repository pattern
- CRUD operasyonlari
- İliskiler (OneToMany, ManyToOne, ManyToMany)
- Lazy vs Eager loading

### 4. REST API
- HTTP metodlari (GET, POST, PUT, DELETE)
- Status kodlari (200, 201, 400, 404, 500)
- Request/Response body
- Path variables vs Query parameters

### 5. RabbitMQ (Message Queue)
- Neden message queue kullaniriz?
- Producer ve Consumer nedir?
- Queue, Exchange, Routing Key kavramlari

### 6. Testing (TDD)
- Unit test nedir?
- JUnit 5 temelleri
- Mockito ile mocking
- Test-Driven Development yaklasimi

### 7. Docker
- Container nedir?
- Dockerfile yazimi
- Docker Compose ile multi-container

---

## Proje Yapisi

```
corporate-banking-app/
│
├── backend/
│   ├── account-service/        # Musteri ve hesap yonetimi
│   │   ├── src/main/java/
│   │   │   ├── controller/     # REST API endpoint'leri
│   │   │   ├── service/        # Is mantigi
│   │   │   ├── repository/     # Veritabani islemleri
│   │   │   ├── entity/         # JPA entity'leri
│   │   │   ├── dto/            # Data Transfer Objects
│   │   │   └── exception/      # Hata yonetimi
│   │   └── src/test/java/      # Unit testler
│   │
│   ├── transaction-service/    # Para transferi islemleri
│   │
│   └── notification-service/   # Bildirim servisi (RabbitMQ)
│
├── frontend/                   # React Dashboard
│   ├── src/
│   │   ├── components/         # UI bileşenleri
│   │   ├── pages/              # Sayfa componentleri
│   │   │   └── Learn/          # Egitim sayfalari
│   │   └── services/           # API cagrilari
│
├── docs/                       # Dokumantasyon
│   ├── 00-GIRIS.md            # Bu dosya
│   ├── 01-SPRING-BOOT.md      # Spring Boot temelleri
│   ├── 02-JPA-HIBERNATE.md    # JPA ve Hibernate
│   ├── 03-REST-API.md         # REST API tasarimi
│   ├── 04-RABBITMQ.md         # Message Queue
│   └── 05-TESTING.md          # Test yazimi
│
└── docker-compose.yml          # Tum servisleri ayaga kaldir
```

---

## Nasil Calistirilir?

### Gereksinimler
- Java 17
- Maven 3.9+
- Docker Desktop
- Node.js 18+ (frontend icin)

### Adim Adim Calistirma

```bash
# 1. Projeyi klonla
cd corporate-banking-app

# 2. Docker servislerini baslat (RabbitMQ, PostgreSQL)
docker-compose up -d

# 3. Backend servislerini baslat
cd backend/account-service
mvn spring-boot:run

# 4. Frontend'i baslat (baska terminalde)
cd frontend
npm install
npm start
```

---

## Onemli Kavramlar Sozlugu

| Terim | Aciklama |
|-------|----------|
| **Bean** | Spring tarafindan yonetilen nesne |
| **IoC** | Nesne olusturma kontrolunun framework'e birakilmasi |
| **DI** | Bagimliliklarin disaridan enjekte edilmesi |
| **DTO** | Katmanlar arasi veri tasimak icin kullanilan nesne |
| **Entity** | Veritabani tablosunu temsil eden Java sinifi |
| **Repository** | Veritabani islemlerini yapan katman |
| **Service** | Is mantigi iceren katman |
| **Controller** | HTTP isteklerini karsilayan katman |

---

## Ilerleme Durumu

- [ ] Spring Boot projesi olusturuldu
- [ ] Account Service tamamlandi
- [ ] Transaction Service tamamlandi
- [ ] RabbitMQ entegrasyonu yapildi
- [ ] Unit testler yazildi
- [ ] Frontend tamamlandi
- [ ] Docker Compose hazirlandi

---

Haydi baslayelim! 🚀
