/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                          LEARN PAGE COMPONENT                                 ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Egitici icerik sayfasi. Her teknoloji hakkinda detayli aciklamalar.          ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 */

import { useState } from 'react';
import ReactMarkdown from 'react-markdown';

const topics = [
  {
    id: 'spring-boot',
    title: 'Spring Boot',
    content: `
# Spring Boot Nedir?

Spring Boot, Spring Framework uzerine kurulu bir framework'tur ve Java uygulamalarini hizlica olusturmayi saglar.

## Temel Ozellikler

- **Auto-configuration**: Classpath'teki kutuphanelere gore otomatik yapilandirma
- **Embedded Server**: Tomcat, Jetty gibi sunucular dahili olarak gelir
- **Starter Dependencies**: Hazir bagimlilik paketleri
- **Production Ready**: Actuator ile izleme ve yonetim

## Onemli Annotationlar

\`\`\`java
@SpringBootApplication  // Ana uygulama sinifi
@RestController        // REST API controller
@Service              // Is mantigi sinifi
@Repository           // Veri erisim sinifi
@Autowired            // Dependency injection
\`\`\`

## Uygulama Akisi

1. \`main()\` metodu cagrilir
2. SpringApplication.run() calisir
3. ApplicationContext olusturulur
4. Bean'ler scan edilir ve olusturulur
5. Auto-configuration devreye girer
6. Embedded server baslar
    `,
  },
  {
    id: 'jpa-hibernate',
    title: 'JPA & Hibernate',
    content: `
# JPA ve Hibernate

**JPA (Java Persistence API)**: Java'da veritabani islemleri icin standart API.
**Hibernate**: JPA'nin en populer implementasyonu.

## Entity Nedir?

Entity, veritabani tablosunu temsil eden Java sinifidir.

\`\`\`java
@Entity
@Table(name = "accounts")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String holderName;

    private BigDecimal balance;
}
\`\`\`

## Repository Pattern

Spring Data JPA ile sadece interface tanimlayarak CRUD islemleri yapabilirsiniz:

\`\`\`java
public interface AccountRepository extends JpaRepository<Account, Long> {
    // Spring otomatik implementasyon olusturur
    Optional<Account> findByAccountNumber(String number);
    List<Account> findByStatus(AccountStatus status);
}
\`\`\`

## Query Methods

Method isimlerinden otomatik SQL olusturur:

- \`findByName(String name)\` → WHERE name = ?
- \`findByAgeGreaterThan(int age)\` → WHERE age > ?
- \`findByNameContaining(String str)\` → WHERE name LIKE %?%
    `,
  },
  {
    id: 'rest-api',
    title: 'REST API',
    content: `
# REST API Tasarimi

REST (Representational State Transfer), web servisleri icin bir mimari stildir.

## HTTP Metodlari

| Metod  | Anlami  | Ornek |
|--------|---------|-------|
| GET    | Okuma   | GET /accounts |
| POST   | Olusturma | POST /accounts |
| PUT    | Guncelleme (tam) | PUT /accounts/1 |
| PATCH  | Guncelleme (kismi) | PATCH /accounts/1 |
| DELETE | Silme   | DELETE /accounts/1 |

## HTTP Status Kodlari

- **200 OK**: Basarili
- **201 Created**: Kaynak olusturuldu
- **204 No Content**: Basarili ama icerik yok
- **400 Bad Request**: Hatali istek
- **404 Not Found**: Bulunamadi
- **500 Internal Server Error**: Sunucu hatasi

## Spring Controller Ornegi

\`\`\`java
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    @GetMapping
    public List<AccountDTO> getAll() { ... }

    @GetMapping("/{id}")
    public AccountDTO getById(@PathVariable Long id) { ... }

    @PostMapping
    public ResponseEntity<AccountDTO> create(@RequestBody CreateRequest req) { ... }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { ... }
}
\`\`\`
    `,
  },
  {
    id: 'react-basics',
    title: 'React Temelleri',
    content: `
# React Temelleri

React, component tabanli UI kutuphanesidir.

## Component Nedir?

Yeniden kullanilabilir UI parcalari:

\`\`\`jsx
function Greeting({ name }) {
  return <h1>Merhaba, {name}!</h1>;
}

// Kullanim
<Greeting name="Ahmet" />
\`\`\`

## useState Hook

State yonetimi icin:

\`\`\`jsx
function Counter() {
  const [count, setCount] = useState(0);

  return (
    <div>
      <p>Sayi: {count}</p>
      <button onClick={() => setCount(count + 1)}>Artir</button>
    </div>
  );
}
\`\`\`

## useEffect Hook

Side effect'ler icin (API cagrilari, vb.):

\`\`\`jsx
function UserList() {
  const [users, setUsers] = useState([]);

  useEffect(() => {
    // Component mount oldugunda calisir
    fetch('/api/users')
      .then(res => res.json())
      .then(data => setUsers(data));
  }, []); // Bos array = sadece mount'ta calisir

  return (
    <ul>
      {users.map(user => <li key={user.id}>{user.name}</li>)}
    </ul>
  );
}
\`\`\`
    `,
  },
  {
    id: 'testing',
    title: 'Unit Testing',
    content: `
# Unit Testing

Unit test, kodun en kucuk birimlerini izole olarak test etmektir.

## JUnit 5 Temelleri

\`\`\`java
@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository repository;

    @InjectMocks
    private AccountService service;

    @Test
    @DisplayName("Hesap basariyla olusturulmali")
    void shouldCreateAccountSuccessfully() {
        // GIVEN
        when(repository.save(any())).thenReturn(testAccount);

        // WHEN
        AccountDTO result = service.createAccount(request);

        // THEN
        assertThat(result).isNotNull();
        assertThat(result.getHolderName()).isEqualTo("Test");
        verify(repository).save(any());
    }
}
\`\`\`

## Test Piramidi

\`\`\`
       /\\
      /  \\      E2E Tests (az)
     /────\\
    /      \\    Integration Tests (orta)
   /────────\\
  /          \\  Unit Tests (cok)
 ──────────────
\`\`\`

## Mocking

Bagimliliklari sahte nesnelerle degistirme:

- \`@Mock\`: Sahte nesne olustur
- \`when().thenReturn()\`: Davranis tanimla
- \`verify()\`: Metodun cagrildigini dogrula
    `,
  },
  {
    id: 'architecture',
    title: 'Katmanli Mimari',
    content: `
# Katmanli Mimari (Layered Architecture)

Uygulama kodunu sorumluluga gore katmanlara ayirir.

## Katmanlar

\`\`\`
┌─────────────────────────────────┐
│      Presentation Layer         │  Controller, REST API
│         (Controller)            │
├─────────────────────────────────┤
│       Business Layer            │  Is mantigi, kurallar
│         (Service)               │
├─────────────────────────────────┤
│      Persistence Layer          │  Veritabani islemleri
│        (Repository)             │
├─────────────────────────────────┤
│       Database Layer            │  Veritabani
└─────────────────────────────────┘
\`\`\`

## Neden Katmanli Mimari?

1. **Separation of Concerns**: Her katman tek bir ise odaklanir
2. **Testability**: Katmanlar bagimsiz test edilebilir
3. **Maintainability**: Degisiklikler izole kalir
4. **Reusability**: Katmanlar farkli projelerde kullanilabilir

## DTO Pattern

Entity'leri dogrudan disariya acmak yerine DTO kullaniriz:

- Guvenlik (hassas alanlari gizle)
- Esneklik (API ve DB bagimsiz)
- Performans (gereksiz veriyi tasima)
    `,
  },
  {
    id: 'rabbitmq',
    title: 'RabbitMQ',
    content: `
# RabbitMQ - Message Broker

RabbitMQ, asenkron mesajlasma icin kullanilan message broker'dir.

## Message Broker Nedir?

Postaci gibi dusun - mesaji alir, dogru kisiye iletir, is biter.

\`\`\`
Producer ────► [BROKER] ────► Consumer
              (Postaci)
\`\`\`

## Temel Kavramlar

| Kavram | Aciklama |
|--------|----------|
| Producer | Mesaj gonderen (Transaction Service) |
| Consumer | Mesaj alan (Notification Service) |
| Queue | Mesajlarin beklettigi kuyruk |
| Exchange | Mesajlari queue'lara dagitan router |
| Binding | Exchange-Queue baglantisi |

## Exchange Turleri

1. **Direct**: Routing key ile birebir eslesen queue'ya
2. **Fanout**: Tum bagli queue'lara (broadcast)
3. **Topic**: Pattern matching ile (transfer.*)
4. **Headers**: Header degerlerine gore

## Spring AMQP Ornegi

\`\`\`java
// Mesaj gondermek (Producer)
@Autowired
private RabbitTemplate rabbitTemplate;

rabbitTemplate.convertAndSend(
    "banking.exchange",    // Exchange
    "transfer.completed",  // Routing Key
    event                  // Mesaj
);

// Mesaj almak (Consumer)
@RabbitListener(queues = "notification.queue")
public void handleNotification(Map<String, Object> event) {
    // Bildirim gonder
}
\`\`\`

## Ne Zaman Kullanilir?

- Email/SMS bildirimi gonder
- Uzun suren islemleri arka plana al
- Servisler arasi loose coupling
    `,
  },
  {
    id: 'kafka',
    title: 'Apache Kafka',
    content: `
# Apache Kafka - Event Streaming Platform

Kafka, yuksek hacimli event streaming icin kullanilir.

## Kafka vs RabbitMQ

| Ozellik | RabbitMQ | Kafka |
|---------|----------|-------|
| Model | Message Broker | Event Streaming |
| Mesaj | Teslim edilince silinir | Kalici (gunlerce) |
| Throughput | ~10K msg/sn | ~1M msg/sn |
| Replay | Yok | Var (offset ile) |
| Kullanim | Bildirim, task queue | Log, analiz, audit |

## Temel Kavramlar

### Topic
Mesajlarin kategorize edildigi kanal.
\`\`\`
Topic: transactions
├── Partition 0: [msg1][msg4][msg7]...
├── Partition 1: [msg2][msg5][msg8]...
└── Partition 2: [msg3][msg6][msg9]...
\`\`\`

### Partition
Topic'in paralel parcalari. Siralama SADECE partition icinde garantili.

### Offset
Her mesajin partition icindeki pozisyonu. Consumer nerede kaldigini takip eder.

### Consumer Group
Ayni grup icindeki consumer'lar partition'lari paylaşır.

## Spring Kafka Ornegi

\`\`\`java
// Mesaj gondermek (Producer)
@Autowired
private KafkaTemplate<String, Object> kafkaTemplate;

kafkaTemplate.send("transaction-events", key, event);

// Mesaj almak (Consumer)
@KafkaListener(
    topics = "transaction-events",
    groupId = "analytics-group"
)
public void consume(ConsumerRecord<String, Object> record) {
    // Event isle
    log.info("Partition: {}, Offset: {}",
        record.partition(), record.offset());
}
\`\`\`

## Ne Zaman Kafka?

- Event sourcing (tum olaylari kaydet)
- Audit trail (yasal gereklilik)
- Real-time analytics
- Fraud detection
- Log aggregation
    `,
  },
  {
    id: 'microservices',
    title: 'Microservices',
    content: `
# Microservice Mimarisi

Uygulamayi bagimsiz, kucuk servislere bolme yaklasimi.

## Monolitik vs Microservice

\`\`\`
MONOLITIK               MICROSERVICE
┌───────────┐          ┌───┐ ┌───┐ ┌───┐
│  Account  │          │Acc│ │Trx│ │Not│
│  Transfer │   vs     └───┘ └───┘ └───┘
│  Notif.   │            ▲     ▲     ▲
└───────────┘            └─────┼─────┘
                           Gateway
\`\`\`

## Bu Projede Kullanilan Servisler

| Servis | Port | Gorev |
|--------|------|-------|
| Discovery Service | 8761 | Servis kaydi (Eureka) |
| API Gateway | 8090 | Tek giris noktasi |
| Account Service | 8080 | Hesap CRUD |
| Transaction Service | 8081 | Para transferi |
| Notification Service | 8082 | Bildirim (RabbitMQ) |
| Analytics Service | 8084 | Analiz (Kafka) |

## Service Discovery (Eureka)

Servislerin birbirini bulmasi:
1. Servis Eureka'ya kaydolur
2. Diger servisler Eureka'dan adres sorar
3. Load balancing otomatik

## API Gateway

Tum isteklerin tek giris noktasi:
- Routing: /api/accounts → Account Service
- Load balancing
- Authentication (opsiyonel)
- Rate limiting (opsiyonel)

## Feign Client

Declarative REST client - interface ile servis cagirma:

\`\`\`java
@FeignClient(name = "account-service")
public interface AccountClient {
    @GetMapping("/api/accounts/{id}")
    AccountDTO getAccount(@PathVariable Long id);
}
\`\`\`

## Event-Driven Communication

\`\`\`
Transfer yapildi
      │
      ├──► RabbitMQ ──► Bildirim gonder (SMS)
      │
      └──► Kafka ─────► Event kaydet (Audit)
\`\`\`
    `,
  },
];

function LearnPage() {
  const [activeTopic, setActiveTopic] = useState(topics[0].id);

  const currentTopic = topics.find((t) => t.id === activeTopic);

  return (
    <div className="page learn-page">
      <header className="page-header">
        <h1>Ogrenme Merkezi</h1>
        <p>Projede kullanilan teknolojileri ogren</p>
      </header>

      <div className="learn-container">
        {/* Topic listesi */}
        <nav className="topic-nav">
          {topics.map((topic) => (
            <button
              key={topic.id}
              className={`topic-btn ${activeTopic === topic.id ? 'active' : ''}`}
              onClick={() => setActiveTopic(topic.id)}
            >
              {topic.title}
            </button>
          ))}
        </nav>

        {/* Topic icerigi - ReactMarkdown ile render */}
        <article className="topic-content markdown-content">
          <ReactMarkdown>{currentTopic?.content}</ReactMarkdown>
        </article>
      </div>
    </div>
  );
}

export default LearnPage;
