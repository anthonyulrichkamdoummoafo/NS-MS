import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { getToken } from '../api/client'
import { mediaUrl } from '../api/media'
import { roleLabel, useAuth } from '../auth/AuthContext'

const THEMES = ['forest', 'ocean', 'sunset', 'slate', 'rose']

function shortWhen(iso?: string | null): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  return d.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export function ProfileMenu() {
  const {
    username,
    displayName,
    avatarUrl,
    roles,
    lastAction,
    theme,
    setThemeLocal,
    refreshProfile,
    applyProfile,
    logout,
  } = useAuth()
  const [open, setOpen] = useState(false)
  const [msg, setMsg] = useState('')
  const [busy, setBusy] = useState(false)
  const rootRef = useRef<HTMLDivElement>(null)
  const fileRef = useRef<HTMLInputElement>(null)

  useEffect(() => {
    function onDoc(e: MouseEvent) {
      if (!rootRef.current?.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('mousedown', onDoc)
    return () => document.removeEventListener('mousedown', onDoc)
  }, [])

  const primaryRole = roles[0] ? roleLabel(roles[0]) : 'User'
  const name = displayName || username || 'User'
  const avatarSrc = mediaUrl(avatarUrl, avatarUrl)

  async function saveTheme(next: string) {
    setThemeLocal(next)
    setBusy(true)
    setMsg('')
    try {
      const res = await fetch('/api/profile', {
        method: 'PUT',
        headers: {
          Authorization: `Bearer ${getToken()}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ theme: next, displayName: displayName || '' }),
      })
      if (!res.ok) throw new Error('Could not save theme')
      const profile = await res.json()
      applyProfile(profile)
      setMsg('Theme saved')
    } catch (e) {
      setMsg(e instanceof Error ? e.message : 'Theme save failed')
    } finally {
      setBusy(false)
    }
  }

  async function uploadAvatar(file: File) {
    setBusy(true)
    setMsg('')
    try {
      const form = new FormData()
      form.append('file', file)
      const res = await fetch('/api/profile/avatar', {
        method: 'POST',
        headers: { Authorization: `Bearer ${getToken()}` },
        body: form,
      })
      if (!res.ok) throw new Error('Avatar upload failed')
      const profile = await res.json()
      applyProfile(profile)
      await refreshProfile()
      setMsg('Picture updated')
    } catch (e) {
      setMsg(e instanceof Error ? e.message : 'Upload failed')
    } finally {
      setBusy(false)
      if (fileRef.current) fileRef.current.value = ''
    }
  }

  return (
    <div className="header-dropdown profile-menu" ref={rootRef}>
      <button
        type="button"
        className="profile-trigger"
        aria-expanded={open}
        onClick={() => {
          setOpen((v) => !v)
          if (!open) void refreshProfile().catch(() => undefined)
        }}
      >
        {avatarSrc ? (
          <img className="avatar avatar-sm" src={avatarSrc} alt="" />
        ) : (
          <div className="avatar avatar-sm avatar-fallback">{name.slice(0, 1).toUpperCase()}</div>
        )}
        <span className="profile-trigger-text">
          <strong>{name}</strong>
          <small>{primaryRole}</small>
        </span>
      </button>
      {open && (
        <div className="header-popover profile-popover" role="menu">
          <div className="profile-popover-head">
            {avatarSrc ? (
              <img className="avatar" src={avatarSrc} alt="" />
            ) : (
              <div className="avatar avatar-fallback">{name.slice(0, 1).toUpperCase()}</div>
            )}
            <div>
              <strong>{name}</strong>
              <div className="muted tiny">@{username}</div>
              <div className="role-chips">
                {roles.map((r) => (
                  <span key={r} className="role-chip">{roleLabel(r)}</span>
                ))}
              </div>
            </div>
          </div>

          <div className="header-popover-section">
            <div className="header-popover-title">Last action</div>
            {lastAction ? (
              <p className="tiny">
                {lastAction.summary}
                <span className="muted"> · {shortWhen(lastAction.at)}</span>
              </p>
            ) : (
              <p className="muted tiny">No recent actions yet</p>
            )}
          </div>

          <div className="header-popover-section">
            <div className="header-popover-title">Theme</div>
            <select
              value={theme}
              disabled={busy}
              onChange={(e) => void saveTheme(e.target.value)}
            >
              {THEMES.map((t) => (
                <option key={t} value={t}>{t}</option>
              ))}
            </select>
          </div>

          <div className="header-popover-section">
            <div className="header-popover-title">Profile picture</div>
            <input
              ref={fileRef}
              type="file"
              accept="image/png,image/jpeg,image/gif,image/webp"
              disabled={busy}
              onChange={(e) => {
                const file = e.target.files?.[0]
                if (file) void uploadAvatar(file)
              }}
            />
          </div>

          {msg && <p className="success tiny">{msg}</p>}

          <div className="profile-popover-actions">
            <Link className="btn-link btn-link-secondary" to="/profile" onClick={() => setOpen(false)}>
              Full profile
            </Link>
            <button type="button" className="secondary" onClick={logout}>Log out</button>
          </div>
        </div>
      )}
    </div>
  )
}
