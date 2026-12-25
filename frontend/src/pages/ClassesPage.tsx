import { useMemo, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import { useAcademicYears } from '../hooks/useAcademicYears'
import type { GradeLevel, SchoolClass, Teacher } from '../api/types'

type Mode = 'create' | 'edit' | null
type FeeStructure = {
  schoolClassId?: number | null
  feeCategoryCode: string
  amount: number
}

function money(n: number) {
  return Number(n || 0).toLocaleString()
}

export function ClassesPage() {
  const qc = useQueryClient()
  const { years, effectiveYearId, yearId, setYearId } = useAcademicYears()
  const grades = useQuery({
    queryKey: ['grades'],
    queryFn: () => api<GradeLevel[]>('/api/grade-levels'),
  })
  const teachers = useQuery({
    queryKey: ['teachers', effectiveYearId],
    queryFn: () => api<Teacher[]>(
      effectiveYearId ? `/api/teachers?academicYearId=${effectiveYearId}&active=true` : '/api/teachers?active=true',
    ),
  })
  const classes = useQuery({
    queryKey: ['classes', effectiveYearId],
    enabled: !!effectiveYearId,
    queryFn: () => api<SchoolClass[]>(`/api/classes?academicYearId=${effectiveYearId}`),
  })
  const structures = useQuery({
    queryKey: ['fee-structures', effectiveYearId],
    enabled: !!effectiveYearId,
    queryFn: () => api<FeeStructure[]>(`/api/accounting/structures?academicYearId=${effectiveYearId}`),
  })
  const tuitionByClass = useMemo(() => {
    const map = new Map<number, number>()
    for (const s of structures.data ?? []) {
      if (s.schoolClassId && s.feeCategoryCode === 'TUITION') {
        map.set(s.schoolClassId, Number(s.amount))
      }
    }
    return map
  }, [structures.data])

  const [mode, setMode] = useState<Mode>(null)
  const [selected, setSelected] = useState<SchoolClass | null>(null)
  const [form, setForm] = useState({
    name: '',
    academicYearId: 0,
    gradeLevelId: 0,
    capacity: '' as string | number,
    classTeacherId: '' as number | '',
  })
  const [error, setError] = useState('')

  function openCreate() {
    setSelected(null)
    setForm({
      name: '',
      academicYearId: Number(effectiveYearId) || 0,
      gradeLevelId: 0,
      capacity: '',
      classTeacherId: '',
    })
    setError('')
    setMode('create')
  }

  function openEdit(c: SchoolClass) {
    setSelected(c)
    setForm({
      name: c.name,
      academicYearId: c.academicYearId,
      gradeLevelId: c.gradeLevelId,
      capacity: c.capacity ?? '',
      classTeacherId: c.classTeacherId ?? '',
    })
    setError('')
    setMode('edit')
  }

  const save = useMutation({
    mutationFn: () => {
      const body = {
        name: form.name,
        academicYearId: form.academicYearId,
        gradeLevelId: form.gradeLevelId,
        capacity: form.capacity === '' ? null : Number(form.capacity),
        classTeacherId: form.classTeacherId === '' ? null : Number(form.classTeacherId),
      }
      if (mode === 'edit' && selected) {
        return api(`/api/classes/${selected.id}`, { method: 'PUT', body: JSON.stringify(body) })
      }
      return api('/api/classes', { method: 'POST', body: JSON.stringify(body) })
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['classes'] })
      qc.invalidateQueries({ queryKey: ['year'] })
      setMode(null)
    },
    onError: (err: Error) => setError(err.message),
  })

  return (
    <>
      <div className="panel">
        <div className="toolbar">
          <div>
            <h1>Classes</h1>
            <p className="muted">Filter by academic year. Open a class to set school fees, pupils, subjects, and the class teacher.</p>
          </div>
          <button type="button" onClick={openCreate}>Add class</button>
        </div>
        <div className="row">
          <label>
            Academic year
            <select value={yearId} onChange={(e) => setYearId(e.target.value ? Number(e.target.value) : '')}>
              {years.map((y) => (
                <option key={y.id} value={y.id}>{y.code}{y.active ? ' (present)' : ''}</option>
              ))}
            </select>
          </label>
        </div>
      </div>

      <div className="panel">
        <table>
          <thead>
            <tr>
              <th>Name</th>
              <th>Year</th>
              <th>Grade</th>
              <th>School fees</th>
              <th>Pupils</th>
              <th>Class teacher</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {(classes.data ?? []).map((c) => (
              <tr key={c.id}>
                <td><strong>{c.name}</strong></td>
                <td>{c.academicYearCode}</td>
                <td>{c.gradeLevelName}</td>
                <td>{tuitionByClass.has(c.id) ? `${money(tuitionByClass.get(c.id)!)} XAF` : '-'}</td>
                <td>{c.studentCount ?? 0}</td>
                <td>{c.classTeacherName || '-'}</td>
                <td>
                  <div className="actions">
                    <ButtonLink to={`/classes/${c.id}`} variant="primary">Open</ButtonLink>
                    <button type="button" className="secondary" onClick={() => openEdit(c)}>Edit</button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={mode !== null}
        title={mode === 'edit' ? 'Edit class' : 'Add class'}
        onClose={() => setMode(null)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setMode(null)}>Cancel</button>
            <button type="submit" form="class-form" disabled={save.isPending}>
              {save.isPending ? 'Saving…' : 'Save'}
            </button>
          </>
        }
      >
        <form
          id="class-form"
          className="stack"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            save.mutate()
          }}
        >
          <label>
            Name
            <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
          </label>
          <label>
            Academic year
            <select
              value={form.academicYearId || ''}
              onChange={(e) => setForm({ ...form, academicYearId: Number(e.target.value) })}
              required
              disabled={mode === 'edit'}
            >
              <option value="">Select…</option>
              {years.map((y) => (
                <option key={y.id} value={y.id}>{y.code}</option>
              ))}
            </select>
          </label>
          <label>
            Grade level
            <select
              value={form.gradeLevelId || ''}
              onChange={(e) => setForm({ ...form, gradeLevelId: Number(e.target.value) })}
              required
            >
              <option value="">Select…</option>
              {(grades.data ?? []).map((g) => (
                <option key={g.id} value={g.id}>{g.name}</option>
              ))}
            </select>
          </label>
          <label>
            Capacity
            <input
              type="number"
              min={1}
              value={form.capacity}
              onChange={(e) => setForm({ ...form, capacity: e.target.value })}
            />
          </label>
          <label>
            Class teacher
            <select
              value={form.classTeacherId}
              onChange={(e) => setForm({ ...form, classTeacherId: e.target.value ? Number(e.target.value) : '' })}
            >
              <option value="">None</option>
              {(teachers.data ?? []).map((t) => (
                <option key={t.id} value={t.id}>
                  {t.lastName} {t.firstName} ({t.teacherNumber})
                </option>
              ))}
            </select>
          </label>
          {error && <p className="error">{error}</p>}
        </form>
      </Modal>
    </>
  )
}
