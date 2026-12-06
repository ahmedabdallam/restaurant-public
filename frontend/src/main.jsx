import React, { useEffect, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './styles.css'

async function api(path, options = {}) {
  const response = await fetch(path, { credentials: 'same-origin', ...options })
  if (!response.ok) {
    const body = await response.json().catch(() => ({}))
    throw new Error(body.error || 'Request failed')
  }
  return response.status === 204 ? null : response.json()
}

function Login({ onLogin }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function submit(event) {
    event.preventDefault()
    setBusy(true); setError('')
    try {
      const csrf = await api('/api/auth/csrf')
      const result = await api('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', [csrf.header]: csrf.token },
        body: JSON.stringify({ username, password })
      })
      onLogin(result)
    } catch (err) { setError(err.message) } finally { setBusy(false); setPassword('') }
  }
  return <main className="login"><form onSubmit={submit}>
    <h1>Login monitoring</h1>
    {error && <div className="error" role="alert">{error}</div>}
    <label>Username<input autoComplete="username" value={username} onChange={e => setUsername(e.target.value)} required /></label>
    <label>Password<input type="password" autoComplete="current-password" value={password} onChange={e => setPassword(e.target.value)} required /></label>
    <button disabled={busy}>{busy ? 'Signing in...' : 'Sign in'}</button>
  </form></main>
}

function Monitor({ user, onLogout }) {
  const runtimeConfig = window.APP_CONFIG || {}
  const pollMs = Number(runtimeConfig.pollIntervalMs || import.meta.env.VITE_MONITOR_POLL_INTERVAL_MS || 30000)
  const pageSize = Number(runtimeConfig.pageSize || import.meta.env.VITE_MONITOR_PAGE_SIZE || 25)
  const [from, setFrom] = useState(() => new Date(Date.now() - 24 * 3600 * 1000).toISOString().slice(0, 16))
  const [to, setTo] = useState(() => new Date().toISOString().slice(0, 16))
  const [page, setPage] = useState(0)
  const [data, setData] = useState({ events: [], page: 0, size: pageSize, total: 0 })
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [lastUpdated, setLastUpdated] = useState(null)
  const inFlight = useRef(false)
  async function load() {
    if (inFlight.current) return
    inFlight.current = true
    setLoading(true); setError('')
    try {
      const params = new URLSearchParams({
        from: new Date(from).toISOString(),
        to: new Date(to).toISOString(),
        page: String(page),
        size: String(pageSize)
      })
      const result = await api('/api/events?' + params)
      setData(result); setLastUpdated(new Date())
    } catch (err) { setError(err.message) } finally {
      inFlight.current = false
      setLoading(false)
    }
  }
  useEffect(() => { load(); const id = setInterval(load, pollMs); return () => clearInterval(id) }, [page, from, to])
  async function logout() {
    try {
      const csrf = await api('/api/auth/csrf')
      await api('/api/auth/logout', { method: 'POST', headers: { [csrf.header]: csrf.token } })
    } finally { onLogout() }
  }
  const maxPage = Math.max(0, Math.ceil(data.total / data.size) - 1)
  const matchingEvents = data.events.length
  return <main className="monitor-shell">
    <aside className="sidebar">
      <div className="brand-mark">LM</div>
      <nav aria-label="Primary">
        <button className="nav-item active" aria-current="page"><span className="nav-icon">◉</span>Alerts</button>
        <button className="nav-item" disabled><span className="nav-icon">⌁</span>Activity</button>
        <button className="nav-item" disabled><span className="nav-icon">⚙</span>Rules</button>
      </nav>
      <div className="sidebar-user"><div className="avatar">{user.username.slice(0, 2).toUpperCase()}</div><div><strong>{user.username}</strong><span>Monitoring analyst</span></div></div>
    </aside>

    <div className="monitor-content">
      <header className="monitor-header">
        <div><p className="eyebrow">Fraud operations</p><h1>Customer login alerts</h1></div>
        <button className="signout" onClick={logout}>Sign out</button>
      </header>

      <section className="summary-grid" aria-label="Alert summary">
        <article className="summary-card critical"><div className="summary-icon">!</div><div><span>Matching alerts</span><strong>{matchingEvents}</strong><small>in selected range</small></div></article>
        <article className="summary-card"><div className="summary-icon neutral">✓</div><div><span>Successful logins</span><strong>{matchingEvents ? data.events.filter(e => /success|ok/i.test(e.status || '')).length : 0}</strong><small>matching events</small></div></article>
        <article className="summary-card"><div className="summary-icon warning">×</div><div><span>Failed logins</span><strong>{matchingEvents ? data.events.filter(e => /fail|deny|reject/i.test(e.status || '')).length : 0}</strong><small>matching events</small></div></article>
        <article className="summary-card"><div className="summary-icon source">↗</div><div><span>Event source</span><strong className="source-status">{error ? 'Unavailable' : 'Configured'}</strong><small>{lastUpdated ? `Updated ${lastUpdated.toLocaleTimeString()}` : 'Awaiting first refresh'}</small></div></article>
      </section>

      <section className="filter-panel">
        <div className="filter-heading"><div><strong>Alert timeline</strong><span>Filter matching customer login events</span></div><button className="refresh-button" onClick={load} disabled={loading}><span aria-hidden="true">↻</span>{loading ? 'Refreshing' : 'Refresh now'}</button></div>
        <div className="filter-controls">
          <label>From<input type="datetime-local" value={from} onChange={e => { setPage(0); setFrom(e.target.value) }} /></label>
          <label>To<input type="datetime-local" value={to} onChange={e => { setPage(0); setTo(e.target.value) }} /></label>
          <div className="live-status"><span className={error ? 'status-dot red' : 'status-dot'}></span><div><strong>{error ? 'Source issue' : 'Monitoring live'}</strong><small>Auto-refresh every {Math.round(pollMs / 1000)}s</small></div></div>
        </div>
      </section>

      {error && <div className="alert-banner" role="alert"><div className="alert-symbol">!</div><div><strong>Event source unavailable</strong><p>{error}</p></div></div>}
      {loading && data.events.length === 0 && <div className="table-state"><span className="spinner"></span><strong>Loading login events</strong><p>Querying the configured source…</p></div>}
      {!loading && !error && data.events.length === 0 && <div className="table-state"><div className="empty-icon">✓</div><strong>No matching alerts</strong><p>No customer login events matched the configured rule in this range.</p></div>}

      {data.events.length > 0 && <section className="events-panel">
        <div className="table-toolbar"><div><strong>Matched events</strong><span>{data.total} total result(s)</span></div></div>
        <div className="table-wrap"><table>
          <thead><tr><th>Event time</th><th>Identity</th><th>Activity</th><th>Network / device</th><th>Status</th><th>Channel</th></tr></thead>
          <tbody>{data.events.map((event, i) => {
            const status = event.status || 'Unknown'
            const failed = /fail|deny|reject|blocked/i.test(status)
            return <tr key={event.id || i}>
              <td><strong className="event-time">{event.timestamp ? new Date(event.timestamp).toLocaleTimeString([], {hour:'2-digit',minute:'2-digit',second:'2-digit'}) : '-'}</strong><span className="event-date">{event.timestamp ? new Date(event.timestamp).toLocaleDateString([], {month:'short',day:'numeric',year:'numeric'}) : ''}</span></td>
              <td><span className="customer-id">{event.customerId || '-'}</span><span className="event-date">{event.userName || 'No username'}</span></td>
              <td><strong>{event.eventSubType || event.action || '-'}</strong><span className="event-date">{event.eventType || '-'}</span></td>
              <td><strong>{event.ipAddress || '-'}</strong><span className="event-date">{[event.deviceModel, event.browser].filter(Boolean).join(' · ') || event.platform || '-'}</span></td>
              <td><span className={`status-badge ${failed ? 'danger' : 'positive'}`}>{failed ? '• ' : '• '}{status}</span></td>
              <td><span className="channel">{event.source || '-'}</span></td>
            </tr>
          })}</tbody>
        </table></div>
      </section>}

      <footer className="monitor-footer">
        <span>Last updated: <strong>{lastUpdated ? lastUpdated.toLocaleTimeString() : 'Never'}</strong></span>
        <div className="pagination"><button className="page-button" disabled={page === 0} onClick={() => setPage(p => p - 1)}>← Previous</button><span>{page + 1} / {maxPage + 1}</span><button className="page-button" disabled={page >= maxPage} onClick={() => setPage(p => p + 1)}>Next →</button></div>
      </footer>
    </div>
  </main>
}

function App() {
  const [user, setUser] = useState(null)
  useEffect(() => { api('/api/auth/me').then(setUser).catch(() => setUser(null)) }, [])
  return user ? <Monitor user={user} onLogout={() => setUser(null)} /> : <Login onLogin={setUser} />
}
createRoot(document.getElementById('root')).render(<App />)
