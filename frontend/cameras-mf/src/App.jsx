import React, { useEffect, useState } from 'react';
import { api } from './api.js';

const emptyForm = { name: '', ip: '', rtspUrl: '', username: 'admin', password: '',
  sensitivity: 0.02, minArea: 800, cooldownSeconds: 15 };

export default function App() {
  const [cameras, setCameras] = useState([]);
  const [motion, setMotion] = useState([]);
  const [found, setFound] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [scan, setScan] = useState({ subnet: '', username: 'admin', password: '' });
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  async function load() {
    try {
      setCameras(await api('/api/cameras'));
      setMotion(await api('/api/motion/status').catch(() => []));
      setFound(await api('/api/discovery/cameras/found').catch(() => []));
    } catch (e) { setError(e.message); }
  }
  useEffect(() => { load(); const t = setInterval(load, 5000); return () => clearInterval(t); }, []);
  const motionById = Object.fromEntries(motion.map(m => [m.cameraId, m]));

  async function discover(e) {
    e.preventDefault(); setBusy('scan'); setError(''); setNotice('');
    try {
      const result = await api('/api/discovery/discover', { method: 'POST',
        body: JSON.stringify({ subnet: scan.subnet || null, username: scan.username, password: scan.password }) });
      setFound(result.cameras);
      setNotice(`Varredura em ${result.subnet}: ${result.hostsScanned} hosts em ${(result.durationMs / 1000).toFixed(1)}s — ${result.cameras.length} câmera(s) encontrada(s).`);
    } catch (err) { setError(err.message); } finally { setBusy(''); }
  }
  function useFound(cam) {
    setForm(f => ({ ...f, name: f.name || `Câmera ${cam.ip}`, ip: cam.ip,
      username: scan.username,
      rtspUrl: `rtsp://${scan.username}:${scan.password}@${cam.ip}:${cam.rtspPort}${cam.rtspPath}` }));
    window.scrollTo({ top: document.body.scrollHeight, behavior: 'smooth' });
  }
  async function addCamera(e) {
    e.preventDefault(); setBusy('add'); setError('');
    try {
      await api('/api/cameras', { method: 'POST', body: JSON.stringify({
        ...form, sensitivity: Number(form.sensitivity), minArea: Number(form.minArea),
        cooldownSeconds: Number(form.cooldownSeconds) }) });
      setForm(emptyForm); setNotice('Câmera adicionada. Detecção e pré-buffer iniciam em até 30s.');
      load();
    } catch (err) { setError(err.message); } finally { setBusy(''); }
  }
  async function remove(id, name) {
    if (!confirm(`Remover a câmera ${name}? As gravações existentes são mantidas.`)) return;
    await api(`/api/cameras/${id}`, { method: 'DELETE' }); load();
  }
  const set = (k) => (e) => setForm(f => ({ ...f, [k]: e.target.value }));
  const setScanField = (k) => (e) => setScan(s => ({ ...s, [k]: e.target.value }));

  return (
    <div>
      <h1>Câmeras</h1>
      {error && <p className="error">{error}</p>}
      {notice && <p style={{ color: 'var(--ok)' }}>{notice}</p>}

      <div className="grid">
        {cameras.map(c => {
          const m = motionById[c.id];
          const state = m?.motionRecent ? 'motion' : c.status.toLowerCase();
          return (
            <div className="card" key={c.id}>
              <div className="row" style={{ justifyContent: 'space-between' }}>
                <strong>{c.name}</strong>
                <span className="badge"><span className={`dot ${state}`}/>
                  {m?.motionRecent ? 'MOVIMENTO' : c.status}</span>
              </div>
              <p className="muted">{c.ip}<br/><small>{c.rtspUrlMasked}</small></p>
              <small className="muted">sensibilidade {(c.sensitivity * 100).toFixed(1)}% ·
                área mínima {c.minArea}px · cooldown {c.cooldownSeconds}s</small>
              <div className="row" style={{ marginTop: 12 }}>
                <button className="danger" onClick={() => remove(c.id, c.name)}>Remover</button>
              </div>
            </div>); })}
        {cameras.length === 0 && <div className="card empty">Nenhuma câmera cadastrada.</div>}
      </div>

      <h2 style={{ marginTop: 32 }}>🔍 Descobrir câmeras na rede (YooSee)</h2>
      <form className="card" onSubmit={discover}>
        <div className="grid">
          <label>Subnet (vazio = detectar)<input placeholder="192.168.1.0/24" value={scan.subnet} onChange={setScanField('subnet')}/></label>
          <label>Usuário<input value={scan.username} onChange={setScanField('username')}/></label>
          <label>Senha RTSP/NVR (app YooSee)<input type="password" value={scan.password} onChange={setScanField('password')}/></label>
        </div>
        <button className="primary" style={{ marginTop: 14 }} disabled={busy === 'scan'}>
          {busy === 'scan' ? 'Escaneando a rede…' : 'Escanear rede local'}</button>
        <p className="muted"><small>Testa portas 554/5000/80/8080/8554 e paths /onvif1, /onvif2, /11,
          /live.sdp, /stream1, /h264, validando o stream com ffprobe.</small></p>
      </form>
      {found.length > 0 && (
        <div className="grid" style={{ marginTop: 16 }}>
          {found.map(cam => (
            <div className="card" key={cam.ip + cam.rtspPath}>
              <strong>{cam.ip}</strong> <span className="badge">{cam.vendorHint}</span>
              <p className="muted"><small>{cam.rtspUrlMasked}<br/>
                portas: {cam.openPorts.join(', ')} · stream {cam.streamValidated ? '✅ validado' : '⚠️ não validado'}</small></p>
              <button onClick={() => useFound(cam)}>Usar esta câmera</button>
            </div>))}
        </div>)}

      <h2 style={{ marginTop: 32 }}>➕ Adicionar câmera</h2>
      <form className="card" onSubmit={addCamera}>
        <div className="grid">
          <label>Nome<input required placeholder="Garagem" value={form.name} onChange={set('name')}/></label>
          <label>IP<input placeholder="192.168.1.50" value={form.ip} onChange={set('ip')}/></label>
          <label>URL RTSP<input required placeholder="rtsp://admin:senha@192.168.1.50:554/onvif1" value={form.rtspUrl} onChange={set('rtspUrl')}/></label>
          <label>Usuário<input value={form.username} onChange={set('username')}/></label>
          <label>Senha<input type="password" value={form.password} onChange={set('password')}/></label>
          <label>Sensibilidade (0–1)<input type="number" step="0.005" min="0" max="1" value={form.sensitivity} onChange={set('sensitivity')}/></label>
          <label>Área mínima (px)<input type="number" min="0" value={form.minArea} onChange={set('minArea')}/></label>
          <label>Cooldown (s)<input type="number" min="0" value={form.cooldownSeconds} onChange={set('cooldownSeconds')}/></label>
        </div>
        <button className="primary" style={{ marginTop: 14 }} disabled={busy === 'add'}>
          {busy === 'add' ? 'Salvando…' : 'Adicionar câmera'}</button>
      </form>
    </div>
  );
}
