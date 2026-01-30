package com.ing.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                       RABBITMQ CONFIGURATION                                  ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ RabbitMQ Queue, Exchange ve Binding tanimlamalari.                           ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * RABBITMQ MIMARISI
 * =================
 *
 *   Producer                    RabbitMQ                    Consumer
 *      │                           │                           │
 *      │    1. Mesaj gonder        │                           │
 *      │    (exchange + routingKey)│                           │
 *      ├──────────────────────────>│                           │
 *      │                           │                           │
 *      │                    ┌──────┴──────┐                    │
 *      │                    │   EXCHANGE  │                    │
 *      │                    │  (routing)  │                    │
 *      │                    └──────┬──────┘                    │
 *      │                           │                           │
 *      │                    ┌──────┴──────┐                    │
 *      │                    │   BINDING   │                    │
 *      │                    │ (routingKey)│                    │
 *      │                    └──────┬──────┘                    │
 *      │                           │                           │
 *      │                    ┌──────┴──────┐                    │
 *      │                    │    QUEUE    │                    │
 *      │                    │  (mesajlar) │                    │
 *      │                    └──────┬──────┘                    │
 *      │                           │                           │
 *      │                           │  2. Mesaj ilet            │
 *      │                           ├──────────────────────────>│
 *      │                           │                           │
 *
 * EXCHANGE TURLERI
 * ================
 *
 * 1. DIRECT EXCHANGE
 *    - Routing key ILE BIREBIR ESLEME
 *    - routingKey = "transfer.completed" -> Sadece bu key'e sahip queue'ya git
 *
 * 2. TOPIC EXCHANGE
 *    - PATTERN MATCHING ile esleme
 *    - "transfer.*" -> transfer.completed, transfer.failed, vb.
 *    - "*.completed" -> transfer.completed, payment.completed, vb.
 *    - "#" -> Tum mesajlar
 *
 * 3. FANOUT EXCHANGE
 *    - Routing key YOKSAYILIR
 *    - TUM QUEUE'LARA gonder (broadcast)
 *
 * 4. HEADERS EXCHANGE
 *    - Header attribute'lari ile esleme
 *    - Daha kompleks routing kurallari
 *
 * BU PROJEDE TOPIC EXCHANGE KULLANIYORUZ
 * ======================================
 *
 * Pattern ornekleri:
 * - transfer.* -> Tum transfer event'leri
 * - *.completed -> Tum completed event'leri
 * - banking.# -> banking ile baslayan her sey
 */
@Configuration
public class RabbitMQConfig {

    // Sabitler
    public static final String EXCHANGE_NAME = "banking.exchange";
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String TRANSFER_ROUTING_KEY = "transfer.*";
    public static final String ACCOUNT_ROUTING_KEY = "account.*";

    /**
     * TOPIC EXCHANGE
     * ==============
     * Pattern matching ile routing yapan exchange.
     *
     * @Bean: Spring IoC container'a bu nesneyi kaydet.
     * Spring AMQP otomatik olarak RabbitMQ'da olusturur.
     */
    @Bean
    public TopicExchange bankingExchange() {
        /*
         * TopicExchange parametreleri:
         * - name: Exchange adi
         * - durable: RabbitMQ restart'ta korunsun mu?
         * - autoDelete: Kullanilmayinca silinsin mi?
         */
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    /**
     * QUEUE
     * =====
     * Mesajlarin bekledigi kuyruk.
     * Consumer bu queue'yu dinler.
     */
    @Bean
    public Queue notificationQueue() {
        /*
         * Queue parametreleri:
         * - name: Queue adi
         * - durable: RabbitMQ restart'ta korunsun mu?
         *
         * Durable queue'lar disk'e yazilir.
         * Non-durable queue'lar bellekte tutulur (daha hizli ama kaybolabilir).
         */
        return new Queue(NOTIFICATION_QUEUE, true);
    }

    /**
     * BINDING (Transfer Events)
     * =========================
     * Exchange ile Queue arasindaki baglanti.
     * "transfer.*" pattern'i ile eslesen mesajlar bu queue'ya yonlendirilir.
     *
     * Ornek:
     * - transfer.completed -> ESLESIR
     * - transfer.failed -> ESLESIR
     * - account.created -> ESLESMEZ
     */
    @Bean
    public Binding transferBinding(Queue notificationQueue, TopicExchange bankingExchange) {
        return BindingBuilder
                .bind(notificationQueue)
                .to(bankingExchange)
                .with(TRANSFER_ROUTING_KEY);  // "transfer.*"
    }

    /**
     * BINDING (Account Events)
     * ========================
     * Hesap olaylari icin ikinci bir binding.
     * Ayni queue'ya farkli pattern'ler baglanabilir.
     */
    @Bean
    public Binding accountBinding(Queue notificationQueue, TopicExchange bankingExchange) {
        return BindingBuilder
                .bind(notificationQueue)
                .to(bankingExchange)
                .with(ACCOUNT_ROUTING_KEY);  // "account.*"
    }

    /**
     * MESSAGE CONVERTER
     * =================
     * Java nesnelerini JSON'a, JSON'i Java nesnelerine cevirir.
     *
     * Varsayilan: Java Serialization (binary, okunmaz)
     * Jackson: JSON (okunabilir, debug kolay)
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RABBIT TEMPLATE
     * ===============
     * Mesaj gondermek icin kullanilan helper sinif.
     * JSON converter ile yapilandirilmis.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}
