import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import type { AcademicYear } from '../api/types'

type Mode = 'create' | 'edit' | 'view' | null

const emptyForm = {
  code: '',
  startYear: new Date().getFullYear(),
  endYear: new Date().getFullYear() + 1,
  label: '',
  active: false,
}

export function YearsPage() {
  const qc = useQueryClient()
  const { data = [] } = useQuery({
    queryKey: ['years'],
    queryFn: () => api<AcademicYear[]>('/api/academic-years'),
  })
  const [mode, setMode] = useState<Mode>(null)
  const [selected, setSelected] = useState<AcademicYear | null>(null)
  const [form, setForm] = useState(emptyForm)
  const [error, setError] = useState('')

  function openCreate() {
    setSelected(null)
    setForm(emptyForm)
    setError('')
    setMode('create')
  }

  function openEdit(y: AcademicYear) {
    setSelected(y)
    setForm({
      code: y.code,
      startYear: y.startYear,
      endYear: y.endYear,
      label: y.label,
      active: y.active,
    })
    setError('')
    setMode('edit')
  }

  function openView(y: AcademicYear) {
    setSelected(y)
    setError('')
    setMode('view')
  }

  const save = useMutation({
    mutationFn: () => {
      if (mode === 'edit' && selected) {
        return api(`/api/academic-years/${selected.id}`, {
          method: 'PUT',
          body: JSON.stringify(form),
        })
      }
      return api('/api/academic-years', {
        method: 'POST',
        body: JSON.stringify(form),
      })
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['years'] })
      setMode(null)
    },
    onError: (err: Error) => setError(err.message),
  })

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    save.mutate()
  }

  return (
    <>
      <div className="panel">
        <div className="toolbar">
          <div>
            <h1>Academic years</h1>
            <p className="muted">Create and edit years in a popup. Open a year to browse its classes.</p>
          </div>
          <button type="button" onClick={openCreate}>Add academic year</button>
        </div>
      </div>

      <div className="panel">
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Label</th>
              <th>Range</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {data.map((y) => (
              <tr key={y.id}>
                <td><strong>{y.code}</strong></td>
                <td>{y.label}</td>
                <td>{y.startYear}–{y.endYear}</td>
                <td>{y.active ? 'Active' : 'Inactive'}</td>
                <td>
                  <div className="actions">
                    <button type="button" className="secondary" onClick={() => openView(y)}>View</button>
                    <button type="button" className="secondary" onClick={() => openEdit(y)}>Edit</button>
                    <ButtonLink to={`/years/${y.id}`}>Classes</ButtonLink>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={mode === 'create' || mode === 'edit'}
        title={mode === 'edit' ? 'Edit academic year' : 'Add academic year'}
        onClose={() => setMode(null)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setMode(null)}>Cancel</button>
            <button type="submit" form="year-form" disabled={save.isPending}>
              {save.isPending ? 'Saving…' : 'Save'}
            </button>
          </>
        }
      >
        <form id="year-form" className="stack" onSubmit={onSubmit}>
          <label>Code<input value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required /></label>
          <label>Start year<input type="number" value={form.startYear} onChange={(e) => setForm({ ...form, startYear: Number(e.target.value) })} required /></label>
          <label>End year<input type="number" value={form.endYear} onChange={(e) => setForm({ ...form, endYear: Number(e.target.value) })} required /></label>
          <label>Label<input value={form.label} onChange={(e) => setForm({ ...form, label: e.target.value })} required /></label>
          <label>Active
            <select value={form.active ? 'yes' : 'no'} onChange={(e) => setForm({ ...form, active: e.target.value === 'yes' })}>
              <option value="no">No</option>
              <option value="yes">Yes (present year)</option>
            </select>
          </label>
          {error && <p className="error">{error}</p>}
        </form>
      </Modal>

      <Modal open={mode === 'view'} title="Academic year" onClose={() => setMode(null)}>
        {selected && (
          <>
            <p><strong>{selected.code}</strong> — {selected.label}</p>
            <p className="muted">{selected.startYear}–{selected.endYear}</p>
            <p>{selected.active ? 'This is the present (active) academic year.' : 'Inactive year.'}</p>
            <div className="actions">
              <button type="button" className="secondary" onClick={() => openEdit(selected)}>Edit</button>
              <ButtonLink to={`/years/${selected.id}`} variant="primary">Open classes</ButtonLink>
            </div>
          </>
        )}
      </Modal>
    </>
  )
}
