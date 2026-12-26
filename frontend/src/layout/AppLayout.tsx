import { useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import { NotificationsBell } from './NotificationsBell'
import { ProfileMenu } from './ProfileMenu'
import { LegalLinks } from '../pages/LegalPages'

export function AppLayout() {
  const [navOpen, setNavOpen] = useState(false)

  return (
    <div className={`app-shell${navOpen ? ' nav-open' : ''}`}>
      <header className="topbar">
        <button
          type="button"
          className="secondary menu-toggle"
          aria-expanded={navOpen}
          aria-controls="app-nav"
          onClick={() => setNavOpen((o) => !o)}
        >
          Menu
        </button>
        <div className="brand mobile-only">NS-MS</div>
        <div className="topbar-actions">
          <NotificationsBell />
          <ProfileMenu />
        </div>
      </header>
      <aside className="sidebar" id="app-nav">
        <div className="brand desktop-only">NS-MS</div>
        <nav className="nav" onClick={() => setNavOpen(false)}>
          <NavLink to="/" end>Dashboard</NavLink>
          <NavLink to="/years">Academic years</NavLink>
          <NavLink to="/classes">Classes</NavLink>
          <NavLink to="/subjects">Subjects</NavLink>
          <NavLink to="/students">Students</NavLink>
          <NavLink to="/parents">Parents</NavLink>
          <NavLink to="/teachers">Teachers</NavLink>
          <NavLink to="/accounting">Accounting</NavLink>
          <NavLink to="/reports">Monthly reports</NavLink>
          <NavLink to="/import">Import Excel</NavLink>
          <NavLink to="/profile">Profile & theme</NavLink>
        </nav>
        <div className="sidebar-footer">
          <LegalLinks />
        </div>
      </aside>
      {navOpen && (
        <button
          type="button"
          className="nav-backdrop"
          aria-label="Close menu"
          onClick={() => setNavOpen(false)}
        />
      )}
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
