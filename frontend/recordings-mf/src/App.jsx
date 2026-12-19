import React, { useEffect, useMemo, useState } from 'react';
import { api, apiBlob } from './api.js';

export default function App() {
  const [recordings, setRecordings] = useState([]);
  const [cameras, setCameras] = useState([]);
  const [filter, setFilter] = useState('');
  const [playing, setPlaying] = useState(null); // {id, url}
  const [error, setError] = useState('');

  async function load() {
    try {
      setRecordings(await api('/api/recordings' + (filter ? `?cameraId=${filter}` : '')));
      setCameras(await api('/api/cameras'));
    } catch (e) { setError(e.message); }
  }
  useEffect(() => { load(); }, [filter]);

  const byDay = useMemo(() => {
    const groups = {};
    for (const r of recordings) {
      const day = new Date(r.startedAt).toLocaleDateString('pt-BR');
      (groups[day] ||= []).push(r);
    }
    return groups;
  }, [recordings]);

  async function play(r) {
    try {
      const blob = await apiBlob(`/api/recordings/${r.id}/download`);
      if (playing?.url) URL.revokeObjectURL(playing.url);
      setPlaying({ id: r.id, url: URL.createObjectURL(blob) });
    } catch (e) { setError(e.message); }
  }
  async function download(r) {
    const blob = await apiBlob(`/api/recordings/${r.id}/download`);
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = `${r.cameraName}-${r.startedAt}.mp4`; a.click();
    URL.revokeObjectURL(a.href);
  }
  async function remove(r) {
    if (!confirm('Apagar esta gravação permanentemente?')) return;
    await api(`/api/recordings/${r.id}`, { method: 'DELETE' }); load();
  }

  return (
    <div>
      <h1>Gravações</h1>
      <p className="muted">Somente trechos com movimento — com pré e pós-buffer.</p>
      {error && <p className="error">{error}</p>}
      <div className="row" style={{ marginBottom: 16 }}>
        <select style={{ maxWidth: 280 }} value={filter} onChange={e => setFilter(e.target.value)}>
          <option value="">Todas as câmeras</option>
          {cameras.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <button onClick={load}>Atualizar</button>
      </div>
      {recordings.length === 0 && <div className="card empty">Nenhuma gravação ainda.</div>}
      {Object.entries(byDay).map(([day, items]) => (
        <section key={day}>
          <h2 style={{ marginTop: 24 }}>📅 {day}</h2>
          <div className="grid">
            {items.map(r => (
              <div className="card" key={r.id}>
                <strong>{r.cameraName}</strong>
                <p className="muted">{new Date(r.startedAt).toLocaleTimeString('pt-BR')} →{' '}
                  {new Date(r.endedAt).toLocaleTimeString('pt-BR')}<br/>
                  {(r.sizeBytes / 1024 / 1024).toFixed(1)} MB · score {(r.triggerScore * 100).toFixed(1)}%</p>
                {playing?.id === r.id && <video src={playing.url} controls autoPlay/>}
                <div className="row" style={{ marginTop: 10 }}>
                  <button className="primary" onClick={() => play(r)}>▶ Assistir</button>
                  <button onClick={() => download(r)}>⬇ Baixar</button>
                  <button className="danger" onClick={() => remove(r)}>Apagar</button>
                </div>
              </div>))}
          </div>
        </section>))}
    </div>
  );
}
