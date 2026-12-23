import { useMemo, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import { useAcademicYears } from '../hooks/useAcademicYears'
import type { Subject } from '../api/types'

type Mode = 'create' | 'edit' | 'view' | null

const empty = { code: '', name: '', description: '', active: true }

export function SubjectsPage() {
  const qc = useQueryClient()
  const { years, yearId, setYearId, effectiveYearId } = useAcademicYears()
  const subjects = useQuery({
    queryKey: ['subjects', effectiveYearId],
    enabled: !!effectiveYearId,
    queryFn: () => api<Subject[]>(`/api/subjects?academicYearId=${effectiveYearId}`),
  })

  const [mode, setMode] = useState<Mode>(null)
  const [selected, setSelected] = useState<Subject | null>(null)
  const [form, setForm] = useState(empty)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState<'all' | 'active' | 'inactive'>('all')
  const [assignmentFilter, setAssignmentFilter] = useState<'all' | 'assigned' | 'unassigned'>('all')

  const filteredSubjects = useMemo(() => {
    const q = search.trim().toLowerCase()
    return (subjects.data ?? []).filter((s) => {
      if (statusFilter === 'active' && !s.active) return false
      if (statusFilter === 'inactive' && s.active) return false
      const assigned = (s.assignments ?? []).length > 0
      if (assignmentFilter === 'assigned' && !assigned) return false
      if (assignmentFilter === 'unassigned' && assigned) return false
      if (!q) return true
      return (
        s.code.toLowerCase().includes(q) ||
        s.name.toLowerCase().includes(q) ||
        (s.description || '').toLowerCase().includes(q)
      )
    })
  }, [subjects.data, search, statusFilter, assignmentFilter])

  function openCreate() {
    setSelected(null)
    setForm(empty)
    setError('')
    setMode('create')
  }

  function openEdit(s: Subject) {
    setSelected(s)
    setForm({
      code: s.code,
      name: s.name,
      description: s.description || '',
      active: s.active,
    })
    setError('')
    setMode('edit')
  }

  function openView(s: Subject) {
    setSelected(s)
    setMode('view')
  }

  const save = useMutation({
    mutationFn: () => {
      const body = {
        code: form.code,
        name: form.name,
        description: form.description || null,
        active: form.active,
      }
      if (mode === 'edit' && selected) {
        return api(`/api/subjects/${selected.id}`, { method: 'PUT', body: JSON.stringify(body) })
      }
      return api('/api/subjects', { method: 'POST', body: JSON.stringify(body) })
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['subjects'] })
      setMode(null)
    },
    onError: (e: Error) => setError(e.message),
  })

  const deactivate = useMutation({
    mutationFn: (id: number) => api(`/api/subjects/${id}`, { method: 'DELETE' }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['subjects'] }),
  })

  const activate = useMutation({
    mutationFn: (id: number) => api(`/api/subjects/${id}/activate`, { method: 'POST' }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['subjects'] }),
  })

  return (
    <>
      <div className="panel">
        <div className="toolbar">
          <div>
            <h1>Subjects</h1>
            <p className="muted">
              Subject catalog is shared across years. Filter by academic year to see which classes use each subject and their coefficients.
              Assign subjects from a class page.
            </p>
          </div>
          <button type="button" onClick={openCreate}>Add subject</button>
        </div>
        <div className="row">
          <label>
            Academic year
            <select value={yearId} onChange={(e) => setYearId(Number(e.target.value))}>
              {years.map((y) => (
                <option key={y.id} value={y.id}>{y.code}{y.active ? ' (present)' : ''}</option>
              ))}
            </select>
          </label>
          <label>
            Search
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Code, name, description"
            />
          </label>
          <label>
            Status
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value as typeof statusFilter)}>
              <option value="all">All</option>
              <option value="active">Active</option>
              <option value="inactive">Inactive</option>
            </select>
          </label>
          <label>
            Assignment
            <select value={assignmentFilter} onChange={(e) => setAssignmentFilter(e.target.value as typeof assignmentFilter)}>
              <option value="all">All</option>
              <option value="assigned">Assigned this year</option>
              <option value="unassigned">Not assigned this year</option>
            </select>
          </label>
        </div>
      </div>

      <div className="panel">
        <p className="muted">{filteredSubjects.length} subject{filteredSubjects.length === 1 ? '' : 's'} shown</p>
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Name</th>
              <th>Classes this year</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {filteredSubjects.map((s) => (
              <tr key={s.id}>
                <td><strong>{s.code}</strong></td>
                <td>{s.name}</td>
                <td>
                  {(s.assignments ?? []).length === 0
                    ? <span className="muted">Not assigned</span>
                    : (s.assignments ?? []).map((a) => `${a.schoolClassName} (coef ${a.coefficient})`).join(', ')}
                </td>
                <td>{s.active ? 'Active' : 'Inactive'}</td>
                <td>
                  <div className="actions">
                    <button type="button" className="secondary" onClick={() => openView(s)}>View</button>
                    <button type="button" className="secondary" onClick={() => openEdit(s)}>Edit</button>
                    {s.active ? (
                      <button type="button" className="secondary" onClick={() => deactivate.mutate(s.id)}>Deactivate</button>
                    ) : (
                      <button type="button" className="secondary" onClick={() => activate.mutate(s.id)}>Activate</button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={mode === 'create' || mode === 'edit'}
        title={mode === 'edit' ? 'Edit subject' : 'Add subject'}
        onClose={() => setMode(null)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setMode(null)}>Cancel</button>
            <button type="submit" form="subject-form" disabled={save.isPending}>Save</button>
          </>
        }
      >
        <form
          id="subject-form"
          className="stack"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            save.mutate()
          }}
        >
          <label>Code<input value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required /></label>
          <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></label>
          <label>Description<input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
          <label>
            Active
            <select value={form.active ? 'yes' : 'no'} onChange={(e) => setForm({ ...form, active: e.target.value === 'yes' })}>
              <option value="yes">Yes</option>
              <option value="no">No</option>
            </select>
          </label>
          {error && <p className="error">{error}</p>}
        </form>
      </Modal>

      <Modal open={mode === 'view'} title="Subject" onClose={() => setMode(null)} wide>
        {selected && (
          <>
            <p><strong>{selected.code}</strong> — {selected.name}</p>
            <p className="muted">{selected.description || 'No description'}</p>
            <p>Status: {selected.active ? 'Active' : 'Inactive'}</p>
            <h3>Assigned classes ({years.find((y) => y.id === effectiveYearId)?.code})</h3>
            {(selected.assignments ?? []).length === 0 ? (
              <p className="muted">Not assigned to any class this year. Open a class to assign it.</p>
            ) : (
              <table>
                <thead><tr><th>Class</th><th>Coefficient</th><th></th></tr></thead>
                <tbody>
                  {(selected.assignments ?? []).map((a) => (
                    <tr key={a.schoolClassId}>
                      <td>{a.schoolClassName}</td>
                      <td>{a.coefficient}</td>
                      <td><ButtonLink to={`/classes/${a.schoolClassId}`}>Open class</ButtonLink></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
            <div className="actions" style={{ marginTop: '1rem' }}>
              <button type="button" className="secondary" onClick={() => openEdit(selected)}>Edit</button>
            </div>
          </>
        )}
      </Modal>
    </>
  )
}
