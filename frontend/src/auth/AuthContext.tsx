import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, getToken, setToken } from '../api/client'

export type ProfileSnapshot = {
  username: string
  email?: string
  displayName?: string
  theme?: string
  avatarUrl?: string
  roles: string[]
  permissions: string[]
  lastAction?: { summary: string; at: string } | null
}

type AuthState = {
  token: string | null
  username: string | null
  theme: string
  avatarUrl: string | null
  displayName: string | null
  roles: string[]
  permissions: string[]
  lastAction: { summary: string; at: string } | null
  login: (username: string, password: string) => Promise<void>
  logout: () => void
  refreshProfile: () => Promise<ProfileSnapshot | null>
  setThemeLocal: (theme: string) => void
  applyProfile: (profile: Partial<ProfileSnapshot> & { avatarUrl?: string | null }) => void
}

const AuthContext = createContext<AuthState | null>(null)

function readRoles(): string[] {
  try {
    const raw = localStorage.getItem('nsms_roles')
    return raw ? (JSON.parse(raw) as string[]) : []
  } catch {
    return []
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setTokenState] = useState<string | null>(getToken())
  const [username, setUsername] = useState<string | null>(localStorage.getItem('nsms_user'))
  const [theme, setTheme] = useState(localStorage.getItem('nsms_theme') || 'forest')
  const [avatarUrl, setAvatarUrl] = useState<string | null>(localStorage.getItem('nsms_avatar'))
  const [displayName, setDisplayName] = useState<string | null>(localStorage.getItem('nsms_display'))
  const [roles, setRoles] = useState<string[]>(readRoles())
  const [permissions, setPermissions] = useState<string[]>([])
  const [lastAction, setLastAction] = useState<{ summary: string; at: string } | null>(null)

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme)
  }, [theme])

  useEffect(() => {
    if (!token) return
    void api<ProfileSnapshot>('/api/profile')
      .then((profile) => {
        applyLocal(profile)
      })
      .catch(() => {
        /* keep cached session fields */
      })
  }, [token])

  function applyLocal(profile: Partial<ProfileSnapshot> & { avatarUrl?: string | null }) {
    if (profile.theme) {
      setTheme(profile.theme)
      localStorage.setItem('nsms_theme', profile.theme)
      document.documentElement.setAttribute('data-theme', profile.theme)
    }
    if (profile.displayName !== undefined) {
      setDisplayName(profile.displayName || null)
      if (profile.displayName) localStorage.setItem('nsms_display', profile.displayName)
      else localStorage.removeItem('nsms_display')
    }
    if (profile.avatarUrl !== undefined) {
      const next = profile.avatarUrl || null
      setAvatarUrl(next)
      if (next) localStorage.setItem('nsms_avatar', next)
      else localStorage.removeItem('nsms_avatar')
    }
    if (profile.roles) {
      setRoles(profile.roles)
      localStorage.setItem('nsms_roles', JSON.stringify(profile.roles))
    }
    if (profile.permissions) setPermissions(profile.permissions)
    if (profile.lastAction !== undefined) setLastAction(profile.lastAction ?? null)
    if (profile.username) {
      setUsername(profile.username)
      localStorage.setItem('nsms_user', profile.username)
    }
  }

  const value = useMemo<AuthState>(
    () => ({
      token,
      username,
      theme,
      avatarUrl,
      displayName,
      roles,
      permissions,
      lastAction,
      setThemeLocal(next) {
        setTheme(next)
        localStorage.setItem('nsms_theme', next)
        document.documentElement.setAttribute('data-theme', next)
      },
      applyProfile(profile) {
        applyLocal(profile)
      },
      async login(user, password) {
        const res = await api<{
          token: string
          username: string
          roles?: string[]
          theme?: string
          avatarUrl?: string
          displayName?: string
        }>('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ username: user, password }),
        })
        setToken(res.token)
        localStorage.setItem('nsms_user', res.username)
        setTokenState(res.token)
        setUsername(res.username)
        const nextTheme = res.theme || 'forest'
        setTheme(nextTheme)
        localStorage.setItem('nsms_theme', nextTheme)
        setAvatarUrl(res.avatarUrl || null)
        setDisplayName(res.displayName || null)
        if (res.avatarUrl) localStorage.setItem('nsms_avatar', res.avatarUrl)
        else localStorage.removeItem('nsms_avatar')
        if (res.displayName) localStorage.setItem('nsms_display', res.displayName)
        else localStorage.removeItem('nsms_display')
        const nextRoles = res.roles ?? []
        setRoles(nextRoles)
        localStorage.setItem('nsms_roles', JSON.stringify(nextRoles))
        try {
          const profile = await api<ProfileSnapshot>('/api/profile')
          applyLocal(profile)
        } catch {
          /* profile enrichment optional right after login */
        }
      },
      async refreshProfile() {
        const profile = await api<ProfileSnapshot>('/api/profile')
        applyLocal(profile)
        return profile
      },
      logout() {
        setToken(null)
        localStorage.removeItem('nsms_user')
        localStorage.removeItem('nsms_avatar')
        localStorage.removeItem('nsms_display')
        localStorage.removeItem('nsms_roles')
        setTokenState(null)
        setUsername(null)
        setAvatarUrl(null)
        setDisplayName(null)
        setRoles([])
        setPermissions([])
        setLastAction(null)
      },
    }),
    [token, username, theme, avatarUrl, displayName, roles, permissions, lastAction],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth outside provider')
  return ctx
}

export function roleLabel(role: string): string {
  switch (role) {
    case 'ADMIN':
      return 'Administrator'
    case 'SECRETARY':
      return 'Secretary'
    case 'TEACHER':
      return 'Teacher'
    case 'ACCOUNTANT':
      return 'Accountant'
    case 'VIEWER':
      return 'Viewer'
    default:
      return role
  }
}
