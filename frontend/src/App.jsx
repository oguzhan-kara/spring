/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           REACT APP.JSX                                       ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Bu dosya React uygulamasinin ana bilesenidir (component).                    ║
 * ║ Tum sayfalari ve routing'i burada yonetiyoruz.                               ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * REACT NEDIR?
 * ============
 * React, Facebook tarafindan gelistirilen bir JavaScript kutuphanesidir.
 * Component tabanli kullanici arayuzu (UI) olusturmak icin kullanilir.
 *
 * COMPONENT NEDIR?
 * ================
 * Component, yeniden kullanilabilir UI parcasidir.
 * Her component kendi state'ini ve render mantigini icerir.
 */

import { BrowserRouter, Routes, Route, Link } from 'react-router-dom';
import { useState } from 'react';
import HomePage from './pages/HomePage';
import AccountsPage from './pages/AccountsPage';
import LearnPage from './pages/LearnPage';
import './App.css';

function App() {
  const [sidebarOpen, setSidebarOpen] = useState(true);

  return (
    <BrowserRouter>
      <div className="app">
        {/* SIDEBAR */}
        <aside className={`sidebar ${sidebarOpen ? 'open' : 'closed'}`}>
          <div className="sidebar-header">
            <h2>ING Banking</h2>
            <button
              className="toggle-btn"
              onClick={() => setSidebarOpen(!sidebarOpen)}
            >
              {sidebarOpen ? '<' : '>'}
            </button>
          </div>

          <nav className="sidebar-nav">
            <Link to="/" className="nav-item">
              <span className="nav-icon">H</span>
              {sidebarOpen && <span>Ana Sayfa</span>}
            </Link>
            <Link to="/accounts" className="nav-item">
              <span className="nav-icon">$</span>
              {sidebarOpen && <span>Hesaplar</span>}
            </Link>
            <Link to="/learn" className="nav-item">
              <span className="nav-icon">B</span>
              {sidebarOpen && <span>Ogren</span>}
            </Link>
          </nav>

          {sidebarOpen && (
            <div className="sidebar-footer">
              <p>Spring Boot + React</p>
              <p>Egitici Proje</p>
            </div>
          )}
        </aside>

        {/* MAIN CONTENT */}
        <main className="main-content">
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/accounts" element={<AccountsPage />} />
            <Route path="/learn" element={<LearnPage />} />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  );
}

export default App;
