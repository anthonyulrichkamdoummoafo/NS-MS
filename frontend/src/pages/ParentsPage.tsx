import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import { useAcademicYears } from '../hooks/useAcademicYears'
import type { SchoolClass } from '../api/types'

type Parent = {
  id: number
  parentNumber: string
  firstName: string
  lastName: string
  email?: string
  phone?: string
  relationship?: string
  childCount: number
}

type ParentDetail = {
  parent: Parent
  children: {
    studentId: number
    studentNumber: string
    firstName: string
    lastName: string
    currentClassName?: string
    currentYearCode?: string
    relationship?: string
    primaryContact: boolean
  }[]
}

type Mode = 'create' | 'edit' | 'view' | null

export function ParentsPage() {
  const qc = useQueryClient()
  const { years, yearId, setYearId, effectiveYearId } = useAcademicYears()
  const [classId, setClassId] = useState<number | ''>('')
  const [q, setQ] = useState('')
  const [mode, setMode] = useState<Mode>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    relationship: 'Parent',
    academicYearId: 0,
  })
  const [error, setError] = useState('')

  const classes = useQuery({
    queryKey: ['classes', effectiveYearId],
    enabled: !!effectiveYearId,
    queryFn: () => api<SchoolClass[]>(`/api/classes?academicYearId=${effectiveYearId}`),
  })

  const parents = useQuery({
    queryKey: ['parents', effectiveYearId, classId, q],
    enabled: !!effectiveYearId,
    queryFn: () => {
      const p = new URLSearchParams()
      if (effectiveYearId) p.set('academicYearId', String(effectiveYearId))
      if (classId) p.set('classId', String(classId))
      if (q.trim()) p.set('q', q.trim())
      return api<Parent[]>(`/api/parents?${p}`)
    },
  })

  const detail = useQuery({
    queryKey: ['parent', selectedId],
    enabled: !!selectedId && (mode === 'view' || mode === 'edit'),
    queryFn: () => api<ParentDetail>(`/api/parents/${selectedId}`),
  })

  function openCreate() {
    setSelectedId(null)
    setForm({
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      relationship: 'Parent',
      academicYearId: Number(effectiveYearId) || 0,
    })
    setError('')
    setMode('create')
  }

  function openView(id: number) {
    setSelectedId(id)
    setMode('view')
  }

  function openEdit(p: Parent) {
    setSelectedId(p.id)
    setForm({
      firstName: p.firstName,
      lastName: p.lastName,
      email: p.email || '',
      phone: p.phone || '',
      relationship: p.relationship || 'Parent',
      academicYearId: Number(effectiveYearId) || 0,
    })
    setError('')
    setMode('edit')
  }

  const save = useMutation({
    mutationFn: () => {
      if (mode === 'edit' && selectedId) {
        return api(`/api/parents/${selectedId}`, {
          method: 'PUT',
          body: JSON.stringify({
            firstName: form.firstName,
            lastName: form.lastName,
            email: form.email || null,
            phone: form.phone || null,
            relationship: form.relationship || null,
          }),
        })
      }
      return api('/api/parents', {
        method: 'POST',
        body: JSON.stringify({
          firstName: form.firstName,
          lastName: form.lastName,
          email: form.email || null,
          phone: form.phone || null,
          relationship: form.relationship || null,
          academicYearId: form.academicYearId,
        }),
      })
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['parents'] })
      setMode(null)
    },
    onError: (e: Error) => setError(e.message),
  })

  return (
    <>
      <div className="panel">
        <div className="toolbar">
          <div>
            <h1>Parents</h1>
            <p className="muted">Filter by present year and class, or search by name. Add / edit / view use popups.</p>
          </div>
          <button type="button" onClick={openCreate}>Add parent</button>
        </div>
        <div className="row">
          <label>
            Academic year
            <select value={yearId} onChange={(e) => { setYearId(Number(e.target.value)); setClassId('') }}>
              {years.map((y) => (
                <option key={y.id} value={y.id}>{y.code}{y.active ? ' (present)' : ''}</option>
              ))}
            </select>
          </label>
          <label>
            Class
            <select value={classId} onChange={(e) => setClassId(e.target.value ? Number(e.target.value) : '')}>
              <option value="">All classes</option>
              {(classes.data ?? []).map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </label>
          <label>
            Search name
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Name, ID, email, phone" />
          </label>
        </div>
      </div>

      <div className="panel">
        <table>
          <thead>
            <tr>
              <th>Parent ID</th>
              <th>Name</th>
              <th>Contact</th>
              <th>Pupils</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {(parents.data ?? []).map((p) => (
              <tr key={p.id}>
                <td><strong>{p.parentNumber}</strong></td>
                <td>{p.lastName} {p.firstName}</td>
                <td>{p.email || p.phone || '—'}</td>
                <td>{p.childCount}</td>
                <td>
                  <div className="actions">
                    <button type="button" className="secondary" onClick={() => openView(p.id)}>View</button>
                    <button type="button" className="secondary" onClick={() => openEdit(p)}>Edit</button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={mode === 'create' || mode === 'edit'}
        title={mode === 'edit' ? 'Edit parent' : 'Add parent'}
        onClose={() => setMode(null)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setMode(null)}>Cancel</button>
            <button type="submit" form="parent-form" disabled={save.isPending}>Save</button>
          </>
        }
      >
        <form
          id="parent-form"
          className="stack"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            save.mutate()
          }}
        >
          <label>First name<input value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} required /></label>
          <label>Last name<input value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} required /></label>
          <label>Email<input value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></label>
          <label>Phone<input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></label>
          <label>Relationship<input value={form.relationship} onChange={(e) => setForm({ ...form, relationship: e.target.value })} /></label>
          {mode === 'create' && (
            <label>
              ID year
              <select
                value={form.academicYearId || ''}
                onChange={(e) => setForm({ ...form, academicYearId: Number(e.target.value) })}
                required
              >
                {years.map((y) => <option key={y.id} value={y.id}>{y.code}</option>)}
              </select>
            </label>
          )}
          {error && <p className="error">{error}</p>}
        </form>
      </Modal>

      <Modal open={mode === 'view'} title="Parent" onClose={() => setMode(null)} wide>
        {!detail.data ? (
          <p className="muted">Loading…</p>
        ) : (
          <>
            <p>
              <strong>{detail.data.parent.parentNumber}</strong> — {detail.data.parent.lastName}{' '}
              {detail.data.parent.firstName}
            </p>
            <p className="muted">
              {detail.data.parent.email || 'No email'} · {detail.data.parent.phone || 'No phone'}
            </p>
            <h3>Linked pupils</h3>
            {detail.data.children.length === 0 ? (
              <p className="muted">No pupils linked yet.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>Student ID</th>
                    <th>Name</th>
                    <th>Class</th>
                    <th>Year</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {detail.data.children.map((c) => (
                    <tr key={c.studentId}>
                      <td>{c.studentNumber}</td>
                      <td>{c.lastName} {c.firstName}</td>
                      <td>{c.currentClassName || '—'}</td>
                      <td>{c.currentYearCode || '—'}</td>
                      <td><ButtonLink to={`/students/${c.studentId}`}>Open</ButtonLink></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
            <div className="actions" style={{ marginTop: '1rem' }}>
              <button
                type="button"
                className="secondary"
                onClick={() => openEdit(detail.data!.parent)}
              >
                Edit
              </button>
            </div>
          </>
        )}
      </Modal>
    </>
  )
}
