import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import { useAcademicYears } from '../hooks/useAcademicYears'
import type { SchoolClass, Teacher } from '../api/types'

type TeacherDetail = {
  teacher: Teacher
  assignments: {
    id: number
    schoolClassId: number
    className: string
    subjectName: string
    academicYearCode: string
  }[]
  homeroomClasses: {
    id: number
    name: string
    academicYearCode: string
  }[]
}

type Mode = 'create' | 'edit' | 'view' | null

export function TeachersPage() {
  const qc = useQueryClient()
  const { years, yearId, setYearId, effectiveYearId } = useAcademicYears()
  const [classId, setClassId] = useState<number | ''>('')
  const [q, setQ] = useState('')
  const [activeOnly, setActiveOnly] = useState(true)
  const [mode, setMode] = useState<Mode>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    active: true,
    academicYearId: 0,
  })
  const [error, setError] = useState('')

  const classes = useQuery({
    queryKey: ['classes', effectiveYearId],
    enabled: !!effectiveYearId,
    queryFn: () => api<SchoolClass[]>(`/api/classes?academicYearId=${effectiveYearId}`),
  })

  const teachers = useQuery({
    queryKey: ['teachers', effectiveYearId, classId, q, activeOnly],
    enabled: !!effectiveYearId,
    queryFn: () => {
      const p = new URLSearchParams()
      p.set('academicYearId', String(effectiveYearId))
      if (classId) p.set('classId', String(classId))
      if (q.trim()) p.set('q', q.trim())
      if (activeOnly) p.set('active', 'true')
      return api<Teacher[]>(`/api/teachers?${p}`)
    },
  })

  const detail = useQuery({
    queryKey: ['teacher', selectedId, effectiveYearId],
    enabled: !!selectedId && mode === 'view',
    queryFn: () => api<TeacherDetail>(`/api/teachers/${selectedId}?academicYearId=${effectiveYearId}`),
  })

  function openCreate() {
    setSelectedId(null)
    setForm({
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      active: true,
      academicYearId: Number(effectiveYearId) || 0,
    })
    setError('')
    setMode('create')
  }

  function openEdit(t: Teacher) {
    setSelectedId(t.id)
    setForm({
      firstName: t.firstName,
      lastName: t.lastName,
      email: t.email || '',
      phone: t.phone || '',
      active: t.active,
      academicYearId: Number(effectiveYearId) || 0,
    })
    setError('')
    setMode('edit')
  }

  function openView(id: number) {
    setSelectedId(id)
    setMode('view')
  }

  const save = useMutation({
    mutationFn: () => {
      const body = {
        firstName: form.firstName,
        lastName: form.lastName,
        email: form.email || null,
        phone: form.phone || null,
        active: form.active,
        academicYearId: form.academicYearId,
      }
      if (mode === 'edit' && selectedId) {
        return api(`/api/teachers/${selectedId}`, { method: 'PUT', body: JSON.stringify(body) })
      }
      return api('/api/teachers', { method: 'POST', body: JSON.stringify(body) })
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['teachers'] })
      setMode(null)
    },
    onError: (e: Error) => setError(e.message),
  })

  return (
    <>
      <div className="panel">
        <div className="toolbar">
          <div>
            <h1>Teachers</h1>
            <p className="muted">
              Filter by present year, class, and name. View shows classes taught and homeroom classes.
            </p>
          </div>
          <button type="button" onClick={openCreate}>Add teacher</button>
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
            Search
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Name or ID" />
          </label>
          <label>
            Status
            <select value={activeOnly ? 'active' : 'all'} onChange={(e) => setActiveOnly(e.target.value === 'active')}>
              <option value="active">Active only</option>
              <option value="all">All</option>
            </select>
          </label>
        </div>
      </div>

      <div className="panel">
        <table>
          <thead>
            <tr>
              <th>Teacher ID</th>
              <th>Name</th>
              <th>Contact</th>
              <th>Classes this year</th>
              <th>Active</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {(teachers.data ?? []).map((t) => (
              <tr key={t.id}>
                <td><strong>{t.teacherNumber}</strong></td>
                <td>{t.lastName} {t.firstName}</td>
                <td>{t.email || t.phone || '—'}</td>
                <td>{(t.classNames ?? []).join(', ') || '—'}</td>
                <td>{t.active ? 'Yes' : 'No'}</td>
                <td>
                  <div className="actions">
                    <button type="button" className="secondary" onClick={() => openView(t.id)}>View</button>
                    <button type="button" className="secondary" onClick={() => openEdit(t)}>Edit</button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={mode === 'create' || mode === 'edit'}
        title={mode === 'edit' ? 'Edit teacher' : 'Add teacher'}
        onClose={() => setMode(null)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setMode(null)}>Cancel</button>
            <button type="submit" form="teacher-form" disabled={save.isPending}>Save</button>
          </>
        }
      >
        <form
          id="teacher-form"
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
          <label>
            Active
            <select value={form.active ? 'yes' : 'no'} onChange={(e) => setForm({ ...form, active: e.target.value === 'yes' })}>
              <option value="yes">Yes</option>
              <option value="no">No</option>
            </select>
          </label>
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

      <Modal open={mode === 'view'} title="Teacher" onClose={() => setMode(null)} wide>
        {!detail.data ? (
          <p className="muted">Loading…</p>
        ) : (
          <>
            <p>
              <strong>{detail.data.teacher.teacherNumber}</strong> — {detail.data.teacher.lastName}{' '}
              {detail.data.teacher.firstName}
            </p>
            <p className="muted">
              {detail.data.teacher.email || 'No email'} · {detail.data.teacher.phone || 'No phone'}
            </p>
            <h3>Homeroom / class teacher</h3>
            {detail.data.homeroomClasses.length === 0 ? (
              <p className="muted">Not assigned as class teacher.</p>
            ) : (
              <ul>
                {detail.data.homeroomClasses.map((c) => (
                  <li key={c.id}>
                    <ButtonLink to={`/classes/${c.id}`}>{c.name}</ButtonLink> ({c.academicYearCode})
                  </li>
                ))}
              </ul>
            )}
            <h3>Subject teaching assignments</h3>
            {detail.data.assignments.length === 0 ? (
              <p className="muted">No subject assignments this year.</p>
            ) : (
              <table>
                <thead>
                  <tr><th>Class</th><th>Subject</th><th>Year</th><th></th></tr>
                </thead>
                <tbody>
                  {detail.data.assignments.map((a) => (
                    <tr key={a.id}>
                      <td>{a.className}</td>
                      <td>{a.subjectName}</td>
                      <td>{a.academicYearCode}</td>
                      <td><ButtonLink to={`/classes/${a.schoolClassId}`}>Open class</ButtonLink></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
            <div className="actions" style={{ marginTop: '1rem' }}>
              <button type="button" className="secondary" onClick={() => openEdit(detail.data!.teacher)}>
                Edit
              </button>
            </div>
          </>
        )}
      </Modal>
    </>
  )
}
