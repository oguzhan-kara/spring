package com.ing.accountservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                     SPRING BOOT UYGULAMA GIRIS NOKTASI                        ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Bu sinif, Spring Boot uygulamasinin baslangic noktasidir.                    ║
 * ║ `main` metodu calistirildiginda uygulama ayaga kalkar.                       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * @SpringBootApplication ANNOTATION'I NE YAPAR?
 * =============================================
 * Bu annotation aslinda 3 annotation'in birlesimi:
 *
 * 1. @Configuration
 *    - Bu sinifin bir yapilandirma sinifi oldugunu belirtir
 *    - @Bean metodlari tanimlanabilir
 *
 * 2. @EnableAutoConfiguration
 *    - Spring Boot'un "sihirli" kismi!
 *    - Classpath'teki dependency'lere gore otomatik yapilandirma yapar
 *    - Ornek: spring-boot-starter-web varsa Tomcat otomatik baslar
 *    - Ornek: spring-boot-starter-data-jpa varsa DataSource otomatik ayarlanir
 *
 * 3. @ComponentScan
 *    - Bu paketin ve alt paketlerinin taranmasini saglar
 *    - @Component, @Service, @Repository, @Controller annotationli
 *      siniflari otomatik olarak Bean olarak kaydeder
 *
 * DEPENDENCY INJECTION (DI) NASIL CALISIR?
 * ========================================
 * Spring, @ComponentScan ile bulunan tum siniflari "Bean" olarak
 * IoC Container'a (ApplicationContext) kaydeder.
 *
 * Sonra @Autowired ile isaretlenen yerlere bu Bean'leri otomatik
 * olarak enjekte eder (dependency injection).
 *
 * Ornek:
 * ```
 * @Service
 * public class AccountService {
 *     @Autowired  // Spring, AccountRepository bean'ini otomatik enjekte eder
 *     private AccountRepository repository;
 * }
 * ```
 *
 * UYGULAMA NASIL BASLAR?
 * ======================
 * 1. main() metodu cagrilir
 * 2. SpringApplication.run() metodu calisir
 * 3. ApplicationContext olusturulur (IoC Container)
 * 4. Component scan yapilir (@Component, @Service, @Repository, @Controller)
 * 5. Auto-configuration calisir (Tomcat, DataSource, vb.)
 * 6. CommandLineRunner ve ApplicationRunner bean'leri calisir
 * 7. Uygulama hazir! (Started AccountServiceApplication in X seconds)
 *
 * @EnableDiscoveryClient ANNOTATION'I
 * ====================================
 * Bu annotation, servisin Service Discovery mekanizmasina katilmasini saglar.
 *
 * Ne yapar?
 * - Uygulamayi Eureka Server'a kaydeder
 * - Diger servisleri bulma yetenegi kazandirir
 * - DiscoveryClient bean'ini aktif eder
 *
 * Spring Cloud'un "abstract" yaklasimidir:
 * - Eureka kullaniyorsan -> Eureka Client olarak calisir
 * - Consul kullaniyorsan -> Consul Client olarak calisir
 * - Kubernetes kullaniyorsan -> Kubernetes service discovery
 *
 * NOT: Spring Boot 2.4+ sonrasi bu annotation opsiyonel hale geldi.
 * spring-cloud-starter-netflix-eureka-client dependency'si varsa
 * otomatik olarak aktif olur. Ama acikca belirtmek best practice!
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AccountServiceApplication {

    /**
     * Uygulamanin giris noktasi.
     *
     * @param args Komut satiri argumanlari
     *             Ornek: java -jar app.jar --server.port=9090
     *             Bu durumda args = ["--server.port=9090"]
     */
    public static void main(String[] args) {
        /*
         * SpringApplication.run() metodu:
         * 1. Spring ApplicationContext'i olusturur
         * 2. Tum Bean'leri yukler ve bagimliliklari cozumler
         * 3. Web server'i baslatir (varsayilan port: 8080)
         *
         * Donus degeri ConfigurableApplicationContext'tir,
         * bu nesne uzerinden Bean'lere erisebilirsiniz.
         */
        SpringApplication.run(AccountServiceApplication.class, args);
    }
}
