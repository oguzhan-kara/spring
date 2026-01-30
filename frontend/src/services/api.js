/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           API SERVICE                                         ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Backend API ile iletisimi saglayan servis modulu.                            ║
 * ║ Axios kutuphanesi kullanilarak HTTP istekleri yapilir.                       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * AXIOS NEDIR?
 * ============
 * Axios, HTTP istekleri yapmak icin kullanilan populer bir kutuphanedir.
 * fetch API'ye gore avantajlari:
 * - Otomatik JSON donusumu
 * - Request/Response interceptor'lar
 * - Request iptali
 * - Daha iyi hata yonetimi
 *
 * NEDEN API SERVICE OLUSTURUYORUZ?
 * ================================
 * 1. Tek noktadan API konfigurasyonu (base URL, headers)
 * 2. Tekrar kullanim (her component'te ayni kodu yazmamak)
 * 3. Kolay test edilebilirlik
 * 4. Merkezi hata yonetimi
 */

import axios from 'axios';

/*
 * AXIOS INSTANCE
 * ==============
 * Ozel ayarlarla axios instance olusturuyoruz.
 * Bu instance tum API cagrilarinda kullanilacak.
 *
 * MICROSERVICE MIMARISINDE API AKISI:
 * ===================================
 *
 * Frontend (5173)
 *     │
 *     │ /api/accounts
 *     ▼
 * Vite Proxy (development)
 *     │
 *     │ http://localhost:8090/api/accounts
 *     ▼
 * API Gateway (8090)
 *     │
 *     │ /api/accounts/** -> lb://account-service
 *     │ /api/transactions/** -> lb://transaction-service
 *     ▼
 * Eureka Service Discovery (8761)
 *     │
 *     │ account-service -> 192.168.x.x:8080
 *     ▼
 * Account Service (8080)
 *
 * lb:// PREFIX NEDIR?
 * ===================
 * "lb" = Load Balancer
 * Spring Cloud Gateway, Eureka'dan servis adresini bulur
 * ve istegi o servise yonlendirir.
 * Birden fazla instance varsa istekleri dagitir (load balancing).
 */
const api = axios.create({
  // Base URL: Tum istekler bu URL'in onune eklenir
  // Vite proxy sayesinde /api istekleri API Gateway'e yonlendirilir
  // /api/accounts -> API Gateway -> Account Service
  // /api/transactions -> API Gateway -> Transaction Service
  baseURL: '/api',

  // Default headers
  headers: {
    'Content-Type': 'application/json',
  },

  // Request timeout (ms)
  timeout: 10000,
});

/*
 * REQUEST INTERCEPTOR
 * ===================
 * Her istek gonderilmeden once calisir.
 * Token eklemek, loglama yapmak icin kullanilir.
 */
api.interceptors.request.use(
  (config) => {
    // Eger authentication varsa token ekle
    // const token = localStorage.getItem('token');
    // if (token) {
    //   config.headers.Authorization = `Bearer ${token}`;
    // }

    console.log(`[API Request] ${config.method?.toUpperCase()} ${config.url}`);
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

/*
 * RESPONSE INTERCEPTOR
 * ====================
 * Her response alindiktan sonra calisir.
 * Hata yonetimi, loglama icin kullanilir.
 */
api.interceptors.response.use(
  (response) => {
    console.log(`[API Response] ${response.status} ${response.config.url}`);
    return response;
  },
  (error) => {
    // Hata mesajini logla
    console.error('[API Error]', error.response?.data || error.message);

    // 401 Unauthorized ise login sayfasina yonlendir
    // if (error.response?.status === 401) {
    //   window.location.href = '/login';
    // }

    return Promise.reject(error);
  }
);

/*
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           ACCOUNT API METHODS                                 ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 */

export const accountApi = {
  /**
   * Tum hesaplari getir
   * GET /api/accounts
   *
   * ASYNC/AWAIT NEDIR?
   * ==================
   * Asenkron islemleri senkron gibi yazmamizi saglar.
   *
   * async: Fonksiyonun Promise dondugunu belirtir
   * await: Promise'in cozulmesini bekler
   *
   * Eski yontem (Promise chain):
   * api.get('/accounts').then(res => ...).catch(err => ...)
   *
   * Yeni yontem (async/await):
   * const res = await api.get('/accounts')
   */
  getAll: async () => {
    const response = await api.get('/accounts');
    return response.data;
  },

  /**
   * ID ile hesap getir
   * GET /api/accounts/:id
   */
  getById: async (id) => {
    const response = await api.get(`/accounts/${id}`);
    return response.data;
  },

  /**
   * Yeni hesap olustur
   * POST /api/accounts
   *
   * @param {Object} data - { holderName, accountType, initialBalance }
   */
  create: async (data) => {
    const response = await api.post('/accounts', data);
    return response.data;
  },

  /**
   * Para yatir
   * POST /api/accounts/:id/deposit?amount=X
   */
  deposit: async (id, amount) => {
    const response = await api.post(`/accounts/${id}/deposit?amount=${amount}`);
    return response.data;
  },

  /**
   * Para cek
   * POST /api/accounts/:id/withdraw?amount=X
   */
  withdraw: async (id, amount) => {
    const response = await api.post(`/accounts/${id}/withdraw?amount=${amount}`);
    return response.data;
  },

  /**
   * Hesap sil
   * DELETE /api/accounts/:id
   */
  delete: async (id) => {
    await api.delete(`/accounts/${id}`);
  },

  /**
   * Hesap ara
   * GET /api/accounts/search?name=X
   */
  search: async (name) => {
    const response = await api.get(`/accounts/search?name=${name}`);
    return response.data;
  },
};

/*
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                        TRANSACTION API METHODS                                ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Para transferi islemleri icin API metodlari.                                  ║
 * ║                                                                              ║
 * ║ MICROSERVICE MIMARISI:                                                        ║
 * ║ Frontend -> API Gateway -> Transaction Service -> Account Service             ║
 * ║                                              -> RabbitMQ -> Notification Svc  ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 */
export const transactionApi = {
  /**
   * Para transferi yap
   * POST /api/transactions/transfer
   *
   * ISLEM AKISI:
   * ============
   * 1. Frontend, transfer istegi gonderir
   * 2. API Gateway, istegi Transaction Service'e yonlendirir
   * 3. Transaction Service:
   *    a. Feign Client ile Account Service'den hesaplari kontrol eder
   *    b. Kaynak hesaptan para cekilir
   *    c. Hedef hesaba para yatirilir
   *    d. Transaction kaydedilir
   *    e. RabbitMQ'ya event publish edilir
   * 4. Notification Service, event'i dinler ve bildirim gonderir
   *
   * @param {Object} data - {
   *   fromAccountId: number,
   *   toAccountId: number,
   *   amount: number
   * }
   */
  transfer: async (data) => {
    const response = await api.post('/transactions/transfer', data);
    return response.data;
  },

  /**
   * Tum transferleri getir
   * GET /api/transactions
   */
  getAll: async () => {
    const response = await api.get('/transactions');
    return response.data;
  },

  /**
   * Hesaba ait transferleri getir
   * GET /api/transactions/account/:accountId
   */
  getByAccountId: async (accountId) => {
    const response = await api.get(`/transactions/account/${accountId}`);
    return response.data;
  },
};

export default api;
