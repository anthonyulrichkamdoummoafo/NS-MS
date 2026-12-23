import { useEffect, useState, type FormEvent } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { api, getToken } from '../api/client'
import { mediaUrl } from '../api/media'
import { roleLabel, useAuth } from '../auth/AuthContext'

type Profile = {
  username: string
  email: string
  displayName?: string
  theme: string
  avatarUrl?: string
  roles?: string[]
  permissions?: string[]
  lastAction?: { summary: string; at: string } | null
}

const THEMES = ['forest', 'ocean', 'sunset', 'slate', 'rose']

export function ProfilePage() {
  const { refreshProfile, setThemeLocal, applyProfile } = useAuth()
  const profile = useQuery({
    queryKey: ['profile'],
    queryFn: () => api<Profile>('/api/profile'),
  })
  const [displayName, setDisplayName] = useState('')
  const [theme, setTheme] = useState('forest')
  const [msg, setMsg] = useState('')
  const [synced, setSynced] = useState(false)

  const loaded = profile.data

  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const password = useMutation({
    mutationFn: () =>
      api<void>('/api/profile/password', {
        method: 'PUT',
        body: JSON.stringify({ currentPassword, newPassword }),
      }),
    onSuccess: () => {
      setCurrentPassword('')
      setNewPassword('')
    },
  })

  useEffect(() => {
    if (!loaded || synced) return
    setDisplayName(loaded.displayName || '')
    setTheme(loaded.theme || 'forest')
    setSynced(true)
  }, [loaded, synced])

  const save = useMutation({
    mutationFn: () =>
      api<Profile>('/api/profile', {
        method: 'PUT',
        body: JSON.stringify({
          displayName: displayName || '',
          theme: theme || loaded?.theme || 'forest',
        }),
      }),
    onSuccess: async (saved) => {
      setThemeLocal(saved.theme || theme)
      applyProfile(saved)
      await refreshProfile()
      setMsg('Profile saved')
      profile.refetch()
    },
  })

  async function uploadAvatar(file: File) {
    const form = new FormData()
    form.append('file', file)
    const res = await fetch('/api/profile/avatar', {
      method: 'POST',
      headers: { Authorization: `Bearer ${getToken()}` },
      body: form,
    })
    if (!res.ok) throw new Error('Avatar upload failed')
    const saved = (await res.json()) as Profile
    applyProfile(saved)
    await refreshProfile()
    profile.refetch()
    setMsg('Avatar updated')
  }

  if (!loaded) return <div className="panel">Loading profile…</div>

  return (
    <div className="panel">
      <h1>Profile & theme</h1>
      <p className="muted">Signed in as {loaded.username}</p>
      {loaded.avatarUrl && (
        <img
          className="avatar"
          style={{ width: 96, height: 96 }}
          src={mediaUrl(loaded.avatarUrl, loaded.avatarUrl)}
          alt=""
        />
      )}
      <div className="row" style={{ marginTop: '0.75rem' }}>
        {(loaded.roles ?? []).map((r) => (
          <span key={r} className="role-chip">{roleLabel(r)}</span>
        ))}
      </div>
      {loaded.lastAction && (
        <p className="tiny muted" style={{ marginTop: '0.75rem' }}>
          Last action: {loaded.lastAction.summary}
        </p>
      )}
      <form
        className="stack"
        style={{ maxWidth: 420, marginTop: '1rem' }}
        onSubmit={(e: FormEvent) => {
          e.preventDefault()
          save.mutate()
        }}
      >
        <label>
          Display name
          <input
            value={displayName}
            onChange={(e) => setDisplayName(e.target.value)}
          />
        </label>
        <label>
          Theme
          <select
            value={theme}
            onChange={(e) => {
              setTheme(e.target.value)
              setThemeLocal(e.target.value)
            }}
          >
            {THEMES.map((t) => (
              <option key={t} value={t}>{t}</option>
            ))}
          </select>
        </label>
        <label>
          Profile picture
          <input
            type="file"
            accept="image/png,image/jpeg,image/gif,image/webp"
            onChange={(e) => {
              const file = e.target.files?.[0]
              if (file) uploadAvatar(file).catch((err) => setMsg(err.message))
            }}
          />
        </label>
        <button type="submit">Save profile</button>
      </form>
      {msg && <p className="success">{msg}</p>}
      <form
        className="stack"
        style={{ maxWidth: 420, marginTop: '1.5rem' }}
        onSubmit={(e: FormEvent) => {
          e.preventDefault()
          password.mutate()
        }}
      >
        <h2>Change password</h2>
        <label>
          Current password
          <input
            type="password"
            autoComplete="current-password"
            required
            value={currentPassword}
            onChange={(e) => setCurrentPassword(e.target.value)}
          />
        </label>
        <label>
          New password (10 characters or more)
          <input
            type="password"
            autoComplete="new-password"
            required
            minLength={10}
            maxLength={72}
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
          />
        </label>
        <button type="submit" disabled={password.isPending}>Change password</button>
        {password.isSuccess && <p className="success">Password changed</p>}
        {password.isError && <p role="alert">{password.error.message}</p>}
      </form>
    </div>
  )
}
