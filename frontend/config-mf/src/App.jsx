import React, { useEffect, useState } from 'react';
import { api } from './api.js';

export default function App() {
  const [motion, setMotion] = useState(null);
  const [recording, setRecording] = useState(null);
  const [notifications, setNotifications] = useState(null);
  const [prefs, setPrefs] = useState(() => JSON.parse(localStorage.getItem('ths_prefs') || '{}'));
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    api('/api/motion/config').then(setMotion).catch(() => {});
    api('/api/recordings/status').then(setRecording).catch(() => {});
    api('/api/notifications/status').then(setNotifications).catch(() => {});
  }, []);
  function savePrefs(e) {
    e.preventDefault();
    localStorage.setItem('ths_prefs', JSON.stringify(prefs));
    setSaved(true); setTimeout(() => setSaved(false), 2500);
  }
  const set = (k) => (e) => setPrefs(p => ({ ...p, [k]: e.target.value }));
  const yn = (v) => v ? '✅ ativo' : '— desligado';

  return (
    <div>
      <h1>Configurações</h1>
      <p className="muted">Parâmetros de servidor vêm do <code>.env</code> / <code>application.yml</code> —
        aqui você vê o estado atual e ajusta preferências deste navegador.</p>
      <div className="grid">
        <div className="card"><h3>🎯 Detecção de movimento</h3>
          {motion ? <p className="muted">Sensibilidade padrão: {(motion.sensitivity * 100).toFixed(1)}%<br/>
            Área mínima: {motion.minArea}px<br/>Cooldown: {motion.cooldownSeconds}s<br/>
            <small>Por câmera: ajuste na aba Câmeras. Global: MOTION_* no .env.</small></p>
            : <p className="muted">Serviço indisponível.</p>}</div>
        <div className="card"><h3>🎬 Gravação e retenção</h3>
          {recording ? <p className="muted">Pré-buffer: {recording.preBufferSeconds}s ·
            Pós-buffer: {recording.postBufferSeconds}s<br/>
            Retenção: {recording.retentionDays} dias ou {recording.maxStorageGb} GB<br/>
            Uso atual: {(recording.totalBytes / 1024 / 1024).toFixed(1)} MB em {recording.totalRecordings} gravação(ões)</p>
            : <p className="muted">Serviço indisponível.</p>}</div>
        <div className="card"><h3>🔔 Notificações</h3>
          {notifications ? <p className="muted">Telegram: {yn(notifications.telegram)}<br/>
            Discord: {yn(notifications.discord)}<br/>Email: {yn(notifications.email)}<br/>
            Cooldown: {notifications.cooldownSeconds}s<br/>
            <small>Configure TELEGRAM_*, DISCORD_WEBHOOK_URL ou SMTP_* no .env.</small></p>
            : <p className="muted">Serviço indisponível.</p>}</div>
      </div>
      <h2 style={{ marginTop: 28 }}>Preferências locais</h2>
      <form className="card" onSubmit={savePrefs}>
        <div className="grid">
          <label>Nome da casa<input placeholder="Minha Casa" value={prefs.houseName || ''} onChange={set('houseName')}/></label>
          <label>Subnet padrão p/ descoberta<input placeholder="192.168.1.0/24" value={prefs.subnet || ''} onChange={set('subnet')}/></label>
        </div>
        <button className="primary" style={{ marginTop: 14 }}>Salvar</button>
        {saved && <span style={{ color: 'var(--ok)', marginLeft: 12 }}>Salvo ✅</span>}
      </form>
      <div className="card" style={{ marginTop: 16 }}>
        <h3>🔒 Privacidade</h3>
        <p className="muted">Tudo roda na sua rede: vídeos ficam no seu disco, sem nuvem e sem
          assinatura. O sistema grava <strong>somente quando há movimento</strong>.</p>
      </div>
    </div>
  );
}
