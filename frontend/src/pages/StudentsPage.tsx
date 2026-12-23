import { useEffect, useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import { useAcademicYears } from '../hooks/useAcademicYears'
import type { SchoolClass, Student } from '../api/types'

type Mode = 'create' | 'edit' | 'view' | null

const emptyForm = {
  firstName: '',
  lastName: '',
  gender: '',
  academicYearId: 0,
  schoolClassId: 0,
  parent1First: '',
  parent1Last: '',
  parent1Email: '',
  parent1Phone: '',
  parent2First: '',
  parent2Last: '',
  parent2Email: '',
  parent2Phone: '',
}

export function StudentsPage() {
  const qc = useQueryClient()
  const [params] = useSearchParams()
  const { years, yearId, setYearId, effectiveYearId, active } = useAcademicYears()
  const [classId, setClassId] = useState<number | ''>(params.get('classId') ? Number(params.get('classId')) : '')
  const [q, setQ] = useState('')
  const [mode, setMode] = useState<Mode>(null)
  const [selected, setSelected] = useState<Student | null>(null)
  const [form, setForm] = useState(emptyForm)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    if (params.get('yearId')) setYearId(Number(params.get('yearId')))
  }, [params, setYearId])

  const classes = useQuery({
    queryKey: ['classes', effectiveYearId],
    enabled: !!effectiveYearId,
    queryFn: () => api<SchoolClass[]>(`/api/classes?academicYearId=${effectiveYearId}`),
  })

  const students = useQuery({
    queryKey: ['students', effectiveYearId, classId, q],
    enabled: !!effectiveYearId,
    queryFn: () => {
      const p = new URLSearchParams()
      if (effectiveYearId) p.set('academicYearId', String(effectiveYearId))
      if (classId) p.set('classId', String(classId))
      if (q.trim()) p.set('q', q.trim())
      return api<Student[]>(`/api/students?${p}`)
    },
  })

  function openCreate() {
    setSelected(null)
    setForm({
      ...emptyForm,
      academicYearId: Number(effectiveYearId) || active?.id || 0,
      schoolClassId: classId || 0,
    })
    setError('')
    setMode('create')
  }

  function openView(s: Student) {
    setSelected(s)
    setMode('view')
  }

  function openEdit(s: Student) {
    const enrollment = s.enrollments.find((e) => e.academicYearId === effectiveYearId) ?? s.enrollments[0]
    setSelected(s)
    setForm({
      ...emptyForm,
      firstName: s.firstName,
      lastName: s.lastName,
      gender: s.gender || '',
      academicYearId: enrollment?.academicYearId || Number(effectiveYearId) || 0,
      schoolClassId: enrollment?.schoolClassId || 0,
      parent1First: s.parents?.[0]?.firstName || '',
      parent1Last: s.parents?.[0]?.lastName || '',
      parent1Email: s.parents?.[0]?.email || '',
      parent1Phone: s.parents?.[0]?.phone || '',
      parent2First: s.parents?.[1]?.firstName || '',
      parent2Last: s.parents?.[1]?.lastName || '',
      parent2Email: s.parents?.[1]?.email || '',
      parent2Phone: s.parents?.[1]?.phone || '',
    })
    setError('')
    setMode('edit')
  }

  function buildParents() {
    const parents = []
    if (form.parent1First) {
      parents.push({
        id: selected?.parents?.[0]?.id,
        firstName: form.parent1First,
        lastName: form.parent1Last || form.parent1First,
        email: form.parent1Email || null,
        phone: form.parent1Phone || null,
        relationship: 'Parent',
        primaryContact: true,
        financiallyResponsible: true,
      })
    }
    if (form.parent2First) {
      parents.push({
        id: selected?.parents?.[1]?.id,
        firstName: form.parent2First,
        lastName: form.parent2Last || form.parent2First,
        email: form.parent2Email || null,
        phone: form.parent2Phone || null,
        relationship: 'Parent',
        primaryContact: false,
        financiallyResponsible: true,
      })
    }
    return parents
  }

  const save = useMutation({
    mutationFn: () => {
      if (mode === 'edit' && selected) {
        return api<Student>(`/api/students/${selected.id}`, {
          method: 'PUT',
          body: JSON.stringify({
            firstName: form.firstName,
            lastName: form.lastName,
            gender: form.gender || null,
            schoolClassId: form.schoolClassId,
            parents: buildParents(),
          }),
        })
      }
      return api<Student>('/api/students', {
        method: 'POST',
        body: JSON.stringify({
          firstName: form.firstName,
          lastName: form.lastName,
          gender: form.gender || null,
          academicYearId: form.academicYearId,
          schoolClassId: form.schoolClassId,
          parents: buildParents(),
        }),
      })
    },
    onSuccess: (student) => {
      qc.invalidateQueries({ queryKey: ['students'] })
      qc.invalidateQueries({ queryKey: ['parents'] })
      qc.invalidateQueries({ queryKey: ['class'] })
      setMessage(mode === 'edit' ? `Updated ${student.studentNumber}` : `Created ${student.studentNumber}`)
      setMode(null)
    },
    onError: (err: Error) => setError(err.message),
  })

  return (
    <>
      <div className="panel">
        <div className="toolbar">
          <div>
            <h1>Students</h1>
            <p className="muted">Filter by present academic year and class. Add / edit / view use popups.</p>
          </div>
          <button type="button" onClick={openCreate}>Add student</button>
        </div>
        <div className="row">
          <label>
            Academic year
            <select
              value={yearId}
              onChange={(e) => {
                setYearId(Number(e.target.value))
                setClassId('')
              }}
            >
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
            Search name / ID
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="e.g. Nguifo" />
          </label>
        </div>
        {message && <p className="success">{message}</p>}
      </div>

      <div className="panel">
        <table>
          <thead>
            <tr>
              <th>Pupil ID</th>
              <th>Name</th>
              <th>Class</th>
              <th>Parents</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {(students.data ?? []).map((s) => (
              <tr key={s.id}>
                <td><strong>{s.studentNumber}</strong></td>
                <td>{s.lastName} {s.firstName}</td>
                <td>{s.enrollments.find((e) => e.academicYearId === effectiveYearId)?.schoolClassName
                  ?? s.enrollments[0]?.schoolClassName
                  ?? '—'}</td>
                <td>{(s.parents ?? []).map((p) => `${p.lastName} ${p.firstName}`).join(', ') || '—'}</td>
                <td>
                  <div className="actions">
                    <button type="button" className="secondary" onClick={() => openView(s)}>View</button>
                    <button type="button" className="secondary" onClick={() => openEdit(s)}>Edit</button>
                    <ButtonLink to={`/students/${s.id}`}>History / fees</ButtonLink>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={mode === 'create' || mode === 'edit'}
        title={mode === 'edit' ? 'Edit student' : 'Add student'}
        onClose={() => setMode(null)}
        wide
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setMode(null)}>Cancel</button>
            <button type="submit" form="student-form" disabled={save.isPending}>
              {save.isPending ? 'Saving…' : 'Save'}
            </button>
          </>
        }
      >
        <form
          id="student-form"
          className="stack"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            save.mutate()
          }}
        >
          <div className="row">
            <label>First name<input value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} required /></label>
            <label>Last name<input value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} required /></label>
            <label>
              Gender
              <select value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })}>
                <option value="">—</option>
                <option value="M">M</option>
                <option value="F">F</option>
              </select>
            </label>
          </div>
          <div className="row">
            <label>
              Academic year
              <select
                value={form.academicYearId || ''}
                onChange={(e) => setForm({ ...form, academicYearId: Number(e.target.value), schoolClassId: 0 })}
                required
                disabled={mode === 'edit'}
              >
                <option value="">Select…</option>
                {years.map((y) => <option key={y.id} value={y.id}>{y.code}</option>)}
              </select>
            </label>
            <label>
              Class
              <select
                value={form.schoolClassId || ''}
                onChange={(e) => setForm({ ...form, schoolClassId: Number(e.target.value) })}
                required
              >
                <option value="">Select…</option>
                {(classes.data ?? [])
                  .filter((c) => !form.academicYearId || c.academicYearId === form.academicYearId)
                  .map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </label>
          </div>
          <h3>Parents (max 2)</h3>
          <div className="row">
            <label>Parent 1 first<input value={form.parent1First} onChange={(e) => setForm({ ...form, parent1First: e.target.value })} /></label>
            <label>Parent 1 last<input value={form.parent1Last} onChange={(e) => setForm({ ...form, parent1Last: e.target.value })} /></label>
            <label>Parent 1 email<input value={form.parent1Email} onChange={(e) => setForm({ ...form, parent1Email: e.target.value })} /></label>
            <label>Parent 1 phone<input value={form.parent1Phone} onChange={(e) => setForm({ ...form, parent1Phone: e.target.value })} /></label>
          </div>
          <div className="row">
            <label>Parent 2 first<input value={form.parent2First} onChange={(e) => setForm({ ...form, parent2First: e.target.value })} /></label>
            <label>Parent 2 last<input value={form.parent2Last} onChange={(e) => setForm({ ...form, parent2Last: e.target.value })} /></label>
            <label>Parent 2 email<input value={form.parent2Email} onChange={(e) => setForm({ ...form, parent2Email: e.target.value })} /></label>
            <label>Parent 2 phone<input value={form.parent2Phone} onChange={(e) => setForm({ ...form, parent2Phone: e.target.value })} /></label>
          </div>
          {error && <p className="error">{error}</p>}
        </form>
      </Modal>

      <Modal open={mode === 'view'} title="Student" onClose={() => setMode(null)} wide>
        {selected && (
          <>
            <p><strong>{selected.studentNumber}</strong> — {selected.lastName} {selected.firstName}</p>
            <p className="muted">Gender: {selected.gender || '—'}</p>
            <h3>Enrollments</h3>
            <ul>
              {selected.enrollments.map((e) => (
                <li key={e.id}>{e.academicYearCode}: {e.schoolClassName} ({e.status})</li>
              ))}
            </ul>
            <h3>Parents</h3>
            {(selected.parents ?? []).length === 0 ? (
              <p className="muted">No parents linked.</p>
            ) : (
              <ul>
                {(selected.parents ?? []).map((p) => (
                  <li key={p.id}>{p.parentNumber} — {p.lastName} {p.firstName} · {p.email || p.phone || 'no contact'}</li>
                ))}
              </ul>
            )}
            <div className="actions">
              <button type="button" className="secondary" onClick={() => openEdit(selected)}>Edit</button>
              <ButtonLink to={`/students/${selected.id}`} variant="primary">Full history & fees</ButtonLink>
            </div>
          </>
        )}
      </Modal>
    </>
  )
}
