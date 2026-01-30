/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         VITE CONFIGURATION                                    ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Vite, modern bir frontend build araci.                                        ║
 * ║ Webpack'e gore cok daha hizli!                                                ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * PROXY NEDIR?
 * ============
 * Development sirasinda CORS sorunlarini cozumler.
 * Frontend'den /api istekleri backend'e yonlendirilir.
 *
 * MICROSERVICE MIMARISI ONCESI:
 * =============================
 * Frontend: http://localhost:5173
 * Backend:  http://localhost:8080 (direkt baglanti)
 *
 * fetch('/api/accounts') -> http://localhost:8080/api/accounts
 *
 * MICROSERVICE MIMARISI SONRASI:
 * ==============================
 * Frontend: http://localhost:5173
 * API Gateway: http://localhost:8090 (tum istekler buraya)
 *
 * fetch('/api/accounts') -> API Gateway -> Account Service
 * fetch('/api/transactions') -> API Gateway -> Transaction Service
 *
 * API GATEWAY AVANTAJLARI:
 * ========================
 * 1. Tek giris noktasi (Single Entry Point)
 *    - Frontend sadece bir adresi bilir
 *    - Arka planda kac servis oldugu onemli degil
 *
 * 2. Cross-Cutting Concerns
 *    - Authentication/Authorization
 *    - Rate Limiting
 *    - Logging
 *    - Caching
 *
 * 3. Load Balancing
 *    - Ayni servisin birden fazla instance'i varsa
 *    - Gateway istekleri dagitir
 *
 * 4. Service Aggregation
 *    - Birden fazla servis cagrisini tek endpoint'te birlestir
 *
 * DEVELOPMENT vs PRODUCTION
 * =========================
 * Development'ta: Vite proxy kullan (CORS sorunlarini coz)
 * Production'da:  Nginx ile statik dosya serve et + API proxy
 */

import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      /**
       * API GATEWAY PROXY AYARLARI
       * ==========================
       *
       * /api ile baslayan tum istekler API Gateway'e yonlendirilir.
       * API Gateway, istegi ilgili microservice'e iletir.
       *
       * Ornek:
       * GET /api/accounts -> API Gateway (8090) -> Account Service (8080)
       * POST /api/transactions/transfer -> API Gateway (8090) -> Transaction Service (8081)
       *
       * changeOrigin: true
       * - Request header'daki Host'u target'a uygun degistir
       * - Backend, istegin proxy'den geldigini farketmez
       *
       * secure: false
       * - HTTPS sertifikasi dogrulamasini kapat (development icin)
       * - Production'da true olmali!
       *
       * rewrite: (path) => path
       * - Path'i degistirmeden ilet
       * - Ornek: /api/accounts -> /api/accounts (degismez)
       * - Farkli bir path istersen: rewrite: (path) => path.replace(/^\/api/, '/v1/api')
       */
      /**
       * DEVELOPMENT MODU - GATEWAY OLMADAN
       * ==================================
       * Gateway calismadiginda servislere direkt baglan.
       * Production'da Gateway kullanilir.
       */
      '/api/accounts': {
        target: 'http://localhost:8080',  // Account Service direkt
        changeOrigin: true,
        secure: false,
      },
      '/api/transactions': {
        target: 'http://localhost:8081',  // Transaction Service direkt
        changeOrigin: true,
        secure: false,
      },
      '/api/analytics': {
        target: 'http://localhost:8084',  // Analytics Service direkt
        changeOrigin: true,
        secure: false,
      },
      // Gateway calistiginda tek proxy yeterli:
      // '/api': {
      //   target: 'http://localhost:8090',  // API Gateway
      //   changeOrigin: true,
      //   secure: false,
      // },
    },
  },

  /**
   * BUILD AYARLARI (Production icin)
   * ================================
   */
  build: {
    // Output dizini
    outDir: 'dist',
    // Source map olustur (debugging icin)
    sourcemap: true,
    // Chunk boyutu uyarisi (KB)
    chunkSizeWarningLimit: 1000,
  },
})
