import React, { Suspense, lazy, useEffect, useState } from 'react';
import { api, API_URL } from './api.js';
import './shell.css';

// Micro-frontends loaded at runtime via Module Federation.
const CamerasApp = lazy(() => import('cameras/App').catch(() => ({ default: RemoteOffline })));
const RecordingsApp = lazy(() => import('recordings/App').catch(() => ({ default: RemoteOffline })));
const ConfigApp = lazy(() => import('config/App').catch(() => ({ default: RemoteOffline })));
function RemoteOffline() {
  return <div className="card empty">Este módulo está offline. Verifique se o micro-frontend está no ar
    (portas 3001–3003) e recarregue a página.</div>;
}


function Login() {
  const params = new URLSearchParams(window.location.hash.replace(/^#/, ''));
  const failed = params.has('login_error');
  return (
    <div className="login-wrap"><div className="card login-card" style={{ textAlign: 'center' }}>
      <div className="brand">🏠 The House <span>Sec</span></div>
      <p className="muted">Segurança local, gravação só com movimento. Controle 100% seu.</p>
      {failed && <p className="error">Login com Google não concluído. Tente novamente.</p>}
      <button className="primary" style={{ padding: '13px 18px', fontSize: '1rem' }}
        onClick={() => { window.location.href = `${API_URL}/oauth2/authorization/google`; }}>
        Entrar com Google
      </button>
      <small className="muted">Acesso exclusivamente com conta Google.
        O e-mail administrador configurado recebe role ADMIN automaticamente;
        demais usuários entram como USER (somente leitura).</small>
    </div></div>
  );
}

function Dashboard() {
  const [cameras, setCameras] = useState([]);
  const [motion, setMotion] = useState([]);
  const [recordings, setRecordings] = useState([]);
  const [recStatus, setRecStatus] = useState(null);
  const [error, setError] = useState('');
  async function load() {
    try {
      const [c, m, r, s] = await Promise.all([
        api('/api/cameras'), api('/api/motion/status').catch(() => []),
        api('/api/recordings'), api('/api/recordings/status').catch(() => null)]);
      setCameras(c); setMotion(m); setRecordings(r); setRecStatus(s); setError('');
    } catch (e) { setError(e.message); }
  }
  useEffect(() => { load(); const t = setInterval(load, 5000); return () => clearInterval(t); }, []);
  const motionById = Object.fromEntries(motion.map(m => [m.cameraId, m]));
  const recordingIds = new Set(recStatus?.recordingCameraIds || []);
  const online = cameras.filter(c => c.status === 'ONLINE').length;
  return (
    <div>
      <h1>Dashboard</h1>
      <p className="muted">Visão em tempo real — atualiza a cada 5 segundos.</p>
      {error && <p className="error">{error}</p>}
      <div className="stats">
        <div className="card"><div className="stat-num">{cameras.length}</div><div className="muted">câmeras</div></div>
        <div className="card"><div className="stat-num">{online}</div><div className="muted">online</div></div>
        <div className="card"><div className="stat-num">{recordingIds.size}</div><div className="muted">gravando agora</div></div>
        <div className="card"><div className="stat-num">{recordings.length}</div><div className="muted">gravações</div></div>
      </div>
      <h2>Câmeras</h2>
      {cameras.length === 0
        ? <div className="card empty">Nenhuma câmera ainda. Use a aba Câmeras para descobrir ou adicionar.</div>
        : <div className="grid">{cameras.map(c => {
            const m = motionById[c.id];
            const state = recordingIds.has(c.id) ? 'recording' : m?.motionRecent ? 'motion' : c.status.toLowerCase();
            return (
              <div className="card" key={c.id}>
                <div className="row" style={{ justifyContent: 'space-between' }}>
                  <strong>{c.name}</strong>
                  <span className="badge"><span className={`dot ${state}`}/>
                    {state === 'recording' ? 'GRAVANDO' : state === 'motion' ? 'MOVIMENTO' : c.status}</span>
                </div>
                <p className="muted">{c.ip || '—'}<br/><small>{c.rtspUrlMasked}</small></p>
                <small className="muted">Último movimento: {m?.lastMotionAt
                  ? new Date(m.lastMotionAt).toLocaleString('pt-BR') : 'nenhum nesta sessão'}</small>
              </div>); })}
          </div>}
      <h2 style={{ marginTop: 28 }}>Gravações recentes</h2>
      {recordings.length === 0
        ? <div className="card empty">Nenhuma gravação — só gravamos quando há movimento. 🎯</div>
        : <div className="grid">{recordings.slice(0, 6).map(r => (
            <div className="card" key={r.id}><strong>{r.cameraName}</strong>
              <p className="muted">{new Date(r.startedAt).toLocaleString('pt-BR')}<br/>
              {(r.sizeBytes / 1024 / 1024).toFixed(1)} MB · score {(r.triggerScore * 100).toFixed(1)}%</p></div>))}
          </div>}
    </div>
  );
}

export default function App() {
  const [logged, setLogged] = useState(!!localStorage.getItem('ths_token'));
  const [user, setUser] = useState(null);
  const [tab, setTab] = useState('dashboard');
  useEffect(() => {
    // Token arrives in the URL fragment after Google login: #token=...
    const params = new URLSearchParams(window.location.hash.replace(/^#/, ''));
    const token = params.get('token');
    if (token) {
      localStorage.setItem('ths_token', token);
      window.history.replaceState(null, '', window.location.pathname);
      setLogged(true);
    }
    const out = () => { setLogged(false); setUser(null); };
    window.addEventListener('ths:logout', out);
    return () => window.removeEventListener('ths:logout', out);
  }, []);
  useEffect(() => {
    if (logged) api('/api/auth/me').then(setUser).catch(() => {});
  }, [logged]);
  if (!logged) return <Login/>;
  const tabs = [['dashboard', '📊 Dashboard'], ['cameras', '📷 Câmeras'],
                ['recordings', '🎬 Gravações'], ['config', '⚙️ Configurações']];
  return (
    <div className="layout">
      <aside className="sidebar">
        <div><div className="brand">🏠 The House <span>Sec</span></div>
        <div className="tagline">Local-first · só grava com movimento<br/>por Alam Izaguirre (A.I.)</div></div>
        {tabs.map(([id, label]) => (
          <button key={id} className={`nav-btn ${tab === id ? 'active' : ''}`} onClick={() => setTab(id)}>{label}</button>))}
        <div style={{ marginTop: 'auto' }}>
          {user && <div className="muted" style={{ fontSize: '.82rem', padding: '0 14px 8px' }}>
            {user.name || user.email}<br/><span className="badge">{user.role}</span></div>}
          <button className="nav-btn" style={{ width: '100%' }}
            onClick={() => { localStorage.removeItem('ths_token'); setLogged(false); setUser(null); }}>🚪 Sair</button>
        </div>
      </aside>
      <main className="main">
        <Suspense fallback={<div className="card empty">Carregando módulo…</div>}>
          {tab === 'dashboard' && <Dashboard/>}
          {tab === 'cameras' && <CamerasApp/>}
          {tab === 'recordings' && <RecordingsApp/>}
          {tab === 'config' && <ConfigApp/>}
        </Suspense>
      </main>
    </div>
  );
}