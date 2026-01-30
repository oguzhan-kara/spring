package com.ing.analytics.controller;

import com.ing.analytics.service.TransactionEventConsumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         ANALYTICS CONTROLLER                                  ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Kafka'dan toplanan istatistikleri API uzerinden sunar.                       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * BU CONTROLLER'IN AMACI
 * ======================
 *
 * Kafka consumer, arka planda event'leri dinler ve istatistik toplar.
 * Bu controller, toplanan istatistikleri:
 * - Frontend dashboard'a
 * - Monitoring sistemlerine
 * - Diger servislere
 * sunar.
 *
 * GERCEK PROJEDE
 * ==============
 *
 * - Istatistikler veritabaninda saklanir
 * - TimescaleDB, InfluxDB gibi time-series DB kullanilabilir
 * - Grafana ile gorsellestirilir
 * - Prometheus metrikleri expose edilir
 */
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Slf4j
public class AnalyticsController {

    private final TransactionEventConsumer transactionEventConsumer;

    /**
     * Transaction istatistiklerini getir
     *
     * RESPONSE ORNEGI:
     * {
     *   "totalTransactions": 150,
     *   "totalAmount": 75000.00,
     *   "averageAmount": 500.00,
     *   "largestTransaction": 5000.00,
     *   "accountStats": {
     *     "1": 25,
     *     "2": 30,
     *     "3": 15
     *   }
     * }
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        log.info("Istatistikler istendi");
        Map<String, Object> stats = transactionEventConsumer.getStatistics();
        return ResponseEntity.ok(stats);
    }

    /**
     * Servis durumunu kontrol et
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "analytics-service",
                "kafka", "CONNECTED"
        ));
    }
}
