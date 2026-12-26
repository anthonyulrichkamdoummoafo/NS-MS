import { useEffect, useRef, useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { useAcademicYears } from '../hooks/useAcademicYears'

type NotificationItem = {
  id: string
  severity: string
  title: string
  detail: string
  href?: string
  createdAt: string
  read: boolean
}

type NotificationsResponse = {
  count: number
  items: NotificationItem[]
}

export function NotificationsBell() {
  const { effectiveYearId } = useAcademicYears()
  const [open, setOpen] = useState(false)
  const rootRef = useRef<HTMLDivElement>(null)

  const notifications = useQuery({
    queryKey: ['notifications', effectiveYearId],
    queryFn: () =>
      api<NotificationsResponse>(`/api/notifications?academicYearId=${effectiveYearId}`),
    enabled: typeof effectiveYearId === 'number',
    refetchInterval: 15_000,
  })

  const client = useQueryClient()
  async function markRead(keys: string[]) {
    await api('/api/notifications/read', { method: 'POST', body: JSON.stringify(keys) })
    await client.invalidateQueries({ queryKey: ['notifications'] })
  }

  useEffect(() => {
    function onDoc(e: MouseEvent) {
      if (!rootRef.current?.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('mousedown', onDoc)
    return () => document.removeEventListener('mousedown', onDoc)
  }, [])

  const count = notifications.data?.count ?? 0
  const items = notifications.data?.items ?? []

  return (
    <div className="header-dropdown" ref={rootRef}>
      <button
        type="button"
        className="header-icon-btn"
        aria-expanded={open}
        aria-label={count ? `${count} notifications` : 'Notifications'}
        onClick={() => setOpen((v) => !v)}
      >
        <svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none"
          stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0" />
        </svg>
        {count > 0 && <span className="notif-badge">{count > 9 ? '9+' : count}</span>}
      </button>
      {open && (
        <div className="header-popover notif-popover" role="menu">
          <div className="header-popover-title">Notifications</div>
          {count > 0 && (
            <button type="button" onClick={() => markRead(items.filter((i) => !i.read).map((i) => i.id))}>
              Mark all as read
            </button>
          )}
          {notifications.isLoading && <p className="muted tiny">Loading…</p>}
          {!notifications.isLoading && items.length === 0 && (
            <p className="muted tiny">All clear for this year.</p>
          )}
          <ul className="notif-list">
            {items.map((item) => (
              <li key={item.id} className={`notif-item severity-${item.severity}${item.read ? ' is-read' : ''}`}>
                {item.href ? (
                  <Link to={item.href} onClick={() => { setOpen(false); void markRead([item.id]) }}>
                    <strong>{item.title}</strong>
                    <span>{item.detail}</span>
                  </Link>
                ) : (
                  <div>
                    <strong>{item.title}</strong>
                    <span>{item.detail}</span>
                  </div>
                )}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  )
}
