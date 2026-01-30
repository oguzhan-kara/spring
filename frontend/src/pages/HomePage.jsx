/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           HOME PAGE COMPONENT                                 ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Uygulamanin ana sayfasi. Proje hakkinda bilgi ve hizli erisim linkleri.      ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 */

import { Link } from 'react-router-dom';

function HomePage() {
  return (
    <div className="page home-page">
      <header className="page-header">
        <h1>ING Corporate Banking Egitici Proje</h1>
        <p>Spring Boot + React ile Bankacilik Uygulamasi</p>
      </header>

      <section className="info-cards">
        <div className="info-card">
          <h3>Backend Teknolojileri</h3>
          <ul>
            <li>Java 17</li>
            <li>Spring Boot 3.x</li>
            <li>Spring Data JPA</li>
            <li>Hibernate</li>
            <li>H2 Database</li>
            <li>Maven</li>
          </ul>
        </div>

        <div className="info-card">
          <h3>Frontend Teknolojileri</h3>
          <ul>
            <li>React 18</li>
            <li>Vite</li>
            <li>React Router</li>
            <li>Axios</li>
            <li>CSS3</li>
          </ul>
        </div>

        <div className="info-card">
          <h3>Ogrenecekleriniz</h3>
          <ul>
            <li>REST API Tasarimi</li>
            <li>Katmanli Mimari</li>
            <li>Entity-DTO Donusumu</li>
            <li>Exception Handling</li>
            <li>Unit Testing</li>
            <li>API Entegrasyonu</li>
          </ul>
        </div>
      </section>

      <section className="quick-links">
        <h2>Hizli Erisim</h2>
        <div className="link-cards">
          <Link to="/accounts" className="link-card">
            <h3>Hesap Yonetimi</h3>
            <p>Hesap olustur, para yatir/cek, hesap listele</p>
          </Link>

          <Link to="/learn" className="link-card">
            <h3>Ogrenme Merkezi</h3>
            <p>Her teknoloji hakkinda detayli aciklamalar</p>
          </Link>

          <a
            href="http://localhost:8080/swagger-ui/index.html"
            target="_blank"
            rel="noopener noreferrer"
            className="link-card"
          >
            <h3>Swagger UI</h3>
            <p>API dokumantasyonu ve test arayuzu</p>
          </a>

          <a
            href="http://localhost:8080/h2-console"
            target="_blank"
            rel="noopener noreferrer"
            className="link-card"
          >
            <h3>H2 Console</h3>
            <p>Veritabani yonetim arayuzu</p>
          </a>
        </div>
      </section>

      <section className="architecture">
        <h2>Uygulama Mimarisi</h2>
        <pre className="architecture-diagram">
{`
┌─────────────────────────────────────────────────────────────────┐
│                         FRONTEND (React)                         │
│                                                                  │
│  ┌──────────┐    ┌──────────┐    ┌──────────┐                   │
│  │  Pages   │───▶│Services  │───▶│  axios   │                   │
│  │(UI/JSX)  │    │ (API)    │    │ (HTTP)   │                   │
│  └──────────┘    └──────────┘    └────┬─────┘                   │
└───────────────────────────────────────┼─────────────────────────┘
                                        │
                                        │ HTTP REST API
                                        ▼
┌─────────────────────────────────────────────────────────────────┐
│                      BACKEND (Spring Boot)                       │
│                                                                  │
│  ┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐  │
│  │Controller│───▶│ Service  │───▶│Repository│───▶│ Database │  │
│  │ (REST)   │    │ (Logic)  │    │  (JPA)   │    │   (H2)   │  │
│  └──────────┘    └──────────┘    └──────────┘    └──────────┘  │
│                                                                  │
│  Request Flow:  HTTP Request ──▶ DTO ──▶ Entity ──▶ SQL        │
│  Response Flow: HTTP Response ◀── DTO ◀── Entity ◀── Result    │
└─────────────────────────────────────────────────────────────────┘
`}
        </pre>
      </section>
    </div>
  );
}

export default HomePage;
