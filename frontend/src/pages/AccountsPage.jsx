/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                        ACCOUNTS PAGE COMPONENT                                ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Hesap yonetimi sayfasi.                                                      ║
 * ║ - Hesap listesi                                                              ║
 * ║ - Yeni hesap olusturma                                                       ║
 * ║ - Para yatirma/cekme                                                         ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * REACT HOOKS
 * ===========
 * Hooks, function component'lere state ve lifecycle ozellikleri ekler.
 *
 * useState  : Component state'i yonetir
 * useEffect : Side effect'leri yonetir (API cagrilari, subscription'lar)
 * useRef    : DOM referansi veya degismeyen deger tutar
 * useMemo   : Hesaplanan degeri cache'ler
 * useCallback: Fonksiyonu cache'ler
 */

import { useState, useEffect } from 'react';
import { accountApi } from '../services/api';

function AccountsPage() {
  /*
   * STATE TANIMLARI
   * ===============
   * Her state degisikliginde component yeniden render edilir.
   */
  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [showCreateForm, setShowCreateForm] = useState(false);

  // Form state'leri
  const [newAccount, setNewAccount] = useState({
    holderName: '',
    accountType: 'CHECKING',
    initialBalance: 0,
  });

  // Islem modal state'leri
  const [selectedAccount, setSelectedAccount] = useState(null);
  const [transactionAmount, setTransactionAmount] = useState('');
  const [transactionType, setTransactionType] = useState('deposit');

  /*
   * useEffect HOOK
   * ==============
   * Component mount/unmount ve state degisikliklerinde calisir.
   *
   * Syntax:
   * useEffect(callback, dependencies)
   *
   * Dependencies:
   * - []         : Sadece mount'ta calisir (componentDidMount)
   * - [dep]      : dep degistikce calisir
   * - undefined  : Her render'da calisir (onerilmez)
   *
   * Cleanup:
   * useEffect(() => {
   *   // setup
   *   return () => { /* cleanup * / }
   * }, [])
   */
  useEffect(() => {
    // Component mount oldugunda hesaplari yukle
    loadAccounts();
  }, []); // Bos array = sadece mount'ta calisir

  /*
   * API CAGRILARI
   * =============
   * Async fonksiyonlar, bekleyen islemler icin kullanilir.
   * try-catch ile hata yonetimi yapilir.
   */
  const loadAccounts = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await accountApi.getAll();
      setAccounts(data);
    } catch (err) {
      setError('Hesaplar yuklenirken hata olustu: ' + (err.response?.data?.message || err.message));
    } finally {
      setLoading(false);
    }
  };

  const handleCreateAccount = async (e) => {
    /*
     * e.preventDefault()
     * ==================
     * Form submit'in sayfayi yenilemesini engeller.
     * SPA'larda form submit'leri JavaScript ile yonetilir.
     */
    e.preventDefault();

    try {
      await accountApi.create(newAccount);
      setShowCreateForm(false);
      setNewAccount({ holderName: '', accountType: 'CHECKING', initialBalance: 0 });
      loadAccounts(); // Listeyi yenile
    } catch (err) {
      setError('Hesap olusturulurken hata: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleTransaction = async (e) => {
    e.preventDefault();

    try {
      if (transactionType === 'deposit') {
        await accountApi.deposit(selectedAccount.id, transactionAmount);
      } else {
        await accountApi.withdraw(selectedAccount.id, transactionAmount);
      }

      setSelectedAccount(null);
      setTransactionAmount('');
      loadAccounts();
    } catch (err) {
      setError('Islem sirasinda hata: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleDelete = async (id) => {
    if (window.confirm('Bu hesabi silmek istediginizden emin misiniz?')) {
      try {
        await accountApi.delete(id);
        loadAccounts();
      } catch (err) {
        setError('Silme sirasinda hata: ' + (err.response?.data?.message || err.message));
      }
    }
  };

  /*
   * CONDITIONAL RENDERING
   * =====================
   * Kosullara gore farkli JSX render etme.
   *
   * Yontemler:
   * 1. && operatoru: {condition && <Component />}
   * 2. Ternary: {condition ? <A /> : <B />}
   * 3. If-else (fonksiyon icinde)
   */
  if (loading) {
    return <div className="loading">Yukleniyor...</div>;
  }

  return (
    <div className="page accounts-page">
      <header className="page-header">
        <h1>Hesap Yonetimi</h1>
        <button
          className="btn btn-primary"
          onClick={() => setShowCreateForm(true)}
        >
          + Yeni Hesap
        </button>
      </header>

      {/* Hata mesaji */}
      {error && (
        <div className="error-message">
          {error}
          <button onClick={() => setError(null)}>X</button>
        </div>
      )}

      {/* Hesap olusturma formu */}
      {showCreateForm && (
        <div className="modal-overlay">
          <div className="modal">
            <h2>Yeni Hesap Olustur</h2>
            <form onSubmit={handleCreateAccount}>
              <div className="form-group">
                <label>Hesap Sahibi Adi</label>
                <input
                  type="text"
                  value={newAccount.holderName}
                  onChange={(e) =>
                    setNewAccount({ ...newAccount, holderName: e.target.value })
                  }
                  required
                />
              </div>

              <div className="form-group">
                <label>Hesap Turu</label>
                <select
                  value={newAccount.accountType}
                  onChange={(e) =>
                    setNewAccount({ ...newAccount, accountType: e.target.value })
                  }
                >
                  <option value="CHECKING">Vadesiz (Checking)</option>
                  <option value="SAVINGS">Tasarruf (Savings)</option>
                  <option value="DEPOSIT">Mevduat (Deposit)</option>
                  <option value="CORPORATE">Kurumsal (Corporate)</option>
                </select>
              </div>

              <div className="form-group">
                <label>Baslangic Bakiyesi</label>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={newAccount.initialBalance}
                  onChange={(e) =>
                    setNewAccount({
                      ...newAccount,
                      initialBalance: parseFloat(e.target.value) || 0,
                    })
                  }
                />
              </div>

              <div className="form-actions">
                <button type="submit" className="btn btn-primary">
                  Olustur
                </button>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setShowCreateForm(false)}
                >
                  Iptal
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Islem modal */}
      {selectedAccount && (
        <div className="modal-overlay">
          <div className="modal">
            <h2>
              {transactionType === 'deposit' ? 'Para Yatir' : 'Para Cek'}
            </h2>
            <p>Hesap: {selectedAccount.holderName}</p>
            <p>Mevcut Bakiye: {selectedAccount.balance.toFixed(2)} TL</p>

            <form onSubmit={handleTransaction}>
              <div className="form-group">
                <label>Islem Tipi</label>
                <select
                  value={transactionType}
                  onChange={(e) => setTransactionType(e.target.value)}
                >
                  <option value="deposit">Para Yatir</option>
                  <option value="withdraw">Para Cek</option>
                </select>
              </div>

              <div className="form-group">
                <label>Miktar (TL)</label>
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={transactionAmount}
                  onChange={(e) => setTransactionAmount(e.target.value)}
                  required
                />
              </div>

              <div className="form-actions">
                <button type="submit" className="btn btn-primary">
                  Onayla
                </button>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setSelectedAccount(null)}
                >
                  Iptal
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Hesap listesi */}
      <div className="accounts-grid">
        {accounts.length === 0 ? (
          <p className="no-data">Henuz hesap yok. Yeni hesap olusturun.</p>
        ) : (
          /*
           * Array.map() ILE LISTE RENDER
           * =============================
           * React'ta listeler map() ile render edilir.
           * Her eleman icin benzersiz "key" prop'u gerekli.
           *
           * Key neden onemli?
           * - React'in elemanlari takip etmesini saglar
           * - Performansi arttirir
           * - Hatalari onler
           */
          accounts.map((account) => (
            <div key={account.id} className="account-card">
              <div className="account-header">
                <h3>{account.holderName}</h3>
                <span className={`status status-${account.status.toLowerCase()}`}>
                  {account.status}
                </span>
              </div>

              <div className="account-details">
                <p>
                  <strong>Hesap No:</strong> {account.accountNumber}
                </p>
                <p>
                  <strong>Tur:</strong> {account.accountType}
                </p>
                <p className="balance">
                  <strong>Bakiye:</strong>{' '}
                  <span className="amount">{account.balance.toFixed(2)} TL</span>
                </p>
              </div>

              <div className="account-actions">
                <button
                  className="btn btn-success"
                  onClick={() => {
                    setSelectedAccount(account);
                    setTransactionType('deposit');
                  }}
                >
                  Yatir
                </button>
                <button
                  className="btn btn-warning"
                  onClick={() => {
                    setSelectedAccount(account);
                    setTransactionType('withdraw');
                  }}
                >
                  Cek
                </button>
                <button
                  className="btn btn-danger"
                  onClick={() => handleDelete(account.id)}
                >
                  Sil
                </button>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}

export default AccountsPage;
