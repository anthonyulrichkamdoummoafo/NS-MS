import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { BackButton } from '../components/BackButton'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import { OldPupilFees } from '../components/OldPupilFees'
import type { ClassDetail, GradeLevel, Subject, Teacher } from '../api/types'

export function ClassDetailPage() {
  const { id } = useParams()
  const qc = useQueryClient()
  const detail = useQuery({
    queryKey: ['class', id],
    queryFn: () => api<ClassDetail>(`/api/classes/${id}`),
  })
  const grades = useQuery({
    queryKey: ['grades'],
    queryFn: () => api<GradeLevel[]>('/api/grade-levels'),
  })
  const subjects = useQuery({
    queryKey: ['subjects', 'active'],
    queryFn: () => api<Subject[]>('/api/subjects?active=true'),
  })
  const teachers = useQuery({
    queryKey: ['teachers-active'],
    queryFn: () => api<Teacher[]>('/api/teachers?active=true'),
  })

  const [editOpen, setEditOpen] = useState(false)
  const [assignOpen, setAssignOpen] = useState(false)
  const [coefEdit, setCoefEdit] = useState<{ subjectId: number; name: string; coefficient: string } | null>(null)
  const [msg, setMsg] = useState('')
  const [error, setError] = useState('')
  const [editForm, setEditForm] = useState({
    name: '',
    gradeLevelId: 0,
    capacity: '' as string | number,
    classTeacherId: '' as number | '',
  })
  const [assignForm, setAssignForm] = useState({ subjectId: 0, coefficient: '1' })
  const [pupilSearch, setPupilSearch] = useState('')
  const [pupilGender, setPupilGender] = useState('')
  const [subjectSearch, setSubjectSearch] = useState('')
  const [feeAmount, setFeeAmount] = useState('')
  const [feeLabel, setFeeLabel] = useState('')
  const [feeMsg, setFeeMsg] = useState('')
  const [feeErr, setFeeErr] = useState('')

  const c = detail.data?.schoolClass

  type ClassFee = {
    id: number
    amount: number
    currency: string
    label: string
    feeCategoryCode: string
    schoolClassId?: number | null
  }

  const classFees = useQuery({
    queryKey: ['class-fees', c?.academicYearId, id],
    enabled: !!c?.academicYearId && !!id,
    queryFn: () =>
      api<ClassFee[]>(
        `/api/accounting/structures?academicYearId=${c!.academicYearId}&schoolClassId=${id}`,
      ),
  })

  const tuitionFee = useMemo(
    () => (classFees.data ?? []).find((f) => f.feeCategoryCode === 'TUITION') ?? (classFees.data ?? [])[0],
    [classFees.data],
  )

  useEffect(() => {
    if (!tuitionFee) return
    setFeeAmount(String(tuitionFee.amount))
    setFeeLabel(tuitionFee.label || '')
  }, [tuitionFee])

  const filteredPupils = useMemo(() => {
    const list = detail.data?.students ?? []
    const q = pupilSearch.trim().toLowerCase()
    return list.filter((s) => {
      if (pupilGender && (s.gender || '') !== pupilGender) return false
      if (!q) return true
      return (
        s.firstName.toLowerCase().includes(q) ||
        s.lastName.toLowerCase().includes(q) ||
        s.studentNumber.toLowerCase().includes(q)
      )
    })
  }, [detail.data?.students, pupilSearch, pupilGender])

  const filteredClassSubjects = useMemo(() => {
    const list = detail.data?.subjects ?? []
    const q = subjectSearch.trim().toLowerCase()
    if (!q) return list
    return list.filter(
      (s) =>
        s.subjectCode.toLowerCase().includes(q) ||
        s.subjectName.toLowerCase().includes(q),
    )
  }, [detail.data?.subjects, subjectSearch])

  function openEdit() {
    if (!c) return
    setEditForm({
      name: c.name,
      gradeLevelId: c.gradeLevelId,
      capacity: c.capacity ?? '',
      classTeacherId: c.classTeacherId ?? '',
    })
    setError('')
    setEditOpen(true)
  }

  const saveClass = useMutation({
    mutationFn: () =>
      api(`/api/classes/${id}`, {
        method: 'PUT',
        body: JSON.stringify({
          name: editForm.name,
          academicYearId: c!.academicYearId,
          gradeLevelId: editForm.gradeLevelId,
          capacity: editForm.capacity === '' ? null : Number(editForm.capacity),
          classTeacherId: editForm.classTeacherId === '' ? null : Number(editForm.classTeacherId),
        }),
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['class', id] })
      qc.invalidateQueries({ queryKey: ['classes'] })
      setEditOpen(false)
      setMsg('Class updated')
    },
    onError: (e: Error) => setError(e.message),
  })

  const assignSubject = useMutation({
    mutationFn: () =>
      api(`/api/classes/${id}/subjects`, {
        method: 'POST',
        body: JSON.stringify({
          subjectId: assignForm.subjectId,
          coefficient: Number(assignForm.coefficient),
        }),
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['class', id] })
      qc.invalidateQueries({ queryKey: ['subjects'] })
      setAssignOpen(false)
      setAssignForm({ subjectId: 0, coefficient: '1' })
      setMsg('Subject assigned')
    },
    onError: (e: Error) => setError(e.message),
  })

  const updateCoef = useMutation({
    mutationFn: () =>
      api(`/api/classes/${id}/subjects/${coefEdit!.subjectId}`, {
        method: 'PUT',
        body: JSON.stringify({ coefficient: Number(coefEdit!.coefficient) }),
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['class', id] })
      qc.invalidateQueries({ queryKey: ['subjects'] })
      setCoefEdit(null)
      setMsg('Coefficient updated')
    },
    onError: (e: Error) => setError(e.message),
  })

  const removeSubject = useMutation({
    mutationFn: (subjectId: number) =>
      api(`/api/classes/${id}/subjects/${subjectId}`, { method: 'DELETE' }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['class', id] })
      qc.invalidateQueries({ queryKey: ['subjects'] })
      setMsg('Subject removed from class')
    },
  })

  const saveFees = useMutation({
    mutationFn: () =>
      api('/api/accounting/structures/class-fee', {
        method: 'PUT',
        body: JSON.stringify({
          academicYearId: c!.academicYearId,
          schoolClassId: Number(id),
          amount: Number(feeAmount),
          label: feeLabel || undefined,
          applyToPupils: true,
        }),
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['class-fees', c!.academicYearId, id] })
      qc.invalidateQueries({ queryKey: ['accounts'] })
      qc.invalidateQueries({ queryKey: ['old-fees'] })
      setFeeMsg('School fees saved for this class (applied to enrolled pupils)')
      setFeeErr('')
      classFees.refetch()
    },
    onError: (e: Error) => {
      setFeeErr(e.message)
      setFeeMsg('')
    },
  })

  if (detail.isLoading || !detail.data || !c) {
    return <div className="panel">Loading class…</div>
  }

  const assignedIds = new Set(detail.data.subjects.map((s) => s.subjectId))
  const availableSubjects = (subjects.data ?? []).filter((s) => !assignedIds.has(s.id))

  return (
    <>
      <div className="panel">
        <div className="page-nav">
          <BackButton to="/classes" label="Back to classes" />
          <ButtonLink to={`/years/${c.academicYearId}`}>{c.academicYearCode}</ButtonLink>
        </div>
        <div className="toolbar">
          <div>
            <h1>{c.name}</h1>
            <p className="muted">
              {c.gradeLevelName} · {c.academicYearCode}
              {c.capacity ? ` · capacity ${c.capacity}` : ''}
            </p>
            <p>
              Class teacher:{' '}
              <strong>{c.classTeacherName || 'Not assigned'}</strong>
              {c.classTeacherNumber ? ` (${c.classTeacherNumber})` : ''}
            </p>
          </div>
          <button type="button" onClick={openEdit}>Edit class</button>
        </div>
        {msg && <p className="success">{msg}</p>}
      </div>

      <div className="panel">
        <div className="toolbar">
          <h2>Pupils in this class</h2>
          <ButtonLink to={`/students?yearId=${c.academicYearId}&classId=${c.id}`} variant="primary">
            Manage students
          </ButtonLink>
        </div>
        <div className="row">
          <label>
            Search
            <input
              value={pupilSearch}
              onChange={(e) => setPupilSearch(e.target.value)}
              placeholder="Name or pupil ID"
            />
          </label>
          <label>
            Gender
            <select value={pupilGender} onChange={(e) => setPupilGender(e.target.value)}>
              <option value="">All</option>
              <option value="M">M</option>
              <option value="F">F</option>
            </select>
          </label>
        </div>
        {detail.data.students.length === 0 ? (
          <p className="muted">No pupils enrolled yet.</p>
        ) : filteredPupils.length === 0 ? (
          <p className="muted">No pupils match this filter.</p>
        ) : (
          <table>
            <thead>
              <tr>
                <th>Pupil ID</th>
                <th>Name</th>
                <th>Gender</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredPupils.map((s) => (
                <tr key={s.id}>
                  <td>{s.studentNumber}</td>
                  <td>{s.lastName} {s.firstName}</td>
                  <td>{s.gender || '-'}</td>
                  <td>
                    <div className="actions">
                      <ButtonLink to={`/students/${s.id}`}>Open</ButtonLink>
                      <ButtonLink to={`/accounting`}>Fees</ButtonLink>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      <OldPupilFees classId={id!} />

      <div className="panel">
        <div className="toolbar">
          <div>
            <h2>School fees</h2>
            <p className="muted">
              Set the school fees for {c.name} in {c.academicYearCode}. Saving also updates enrolled pupils.
            </p>
          </div>
        </div>
        <form
          className="row"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            if (!feeAmount || Number(feeAmount) < 0) {
              setFeeErr('Enter a valid fee amount')
              return
            }
            saveFees.mutate()
          }}
        >
          <label>
            Amount (XAF)
            <input
              type="number" min="0" step="any"
              value={feeAmount}
              onChange={(e) => setFeeAmount(e.target.value)}
              required
            />
          </label>
          <label>
            Label
            <input
              value={feeLabel}
              onChange={(e) => setFeeLabel(e.target.value)}
              placeholder={`${c.name} school fees ${c.academicYearCode}`}
            />
          </label>
          <button type="submit" disabled={saveFees.isPending}>
            {saveFees.isPending ? 'Saving…' : 'Save school fees'}
          </button>
        </form>
        {feeMsg && <p className="success">{feeMsg}</p>}
        {feeErr && <p className="error">{feeErr}</p>}
        {!tuitionFee && !classFees.isLoading && (
          <p className="muted">No class-specific fee yet. Grade default is used until you save one here.</p>
        )}
      </div>

      <div className="panel">
        <div className="toolbar">
          <div>
            <h2>Subjects & coefficients</h2>
            <p className="muted">Assign subjects to this class and set the coefficient per subject.</p>
          </div>
          <button type="button" onClick={() => { setError(''); setAssignOpen(true) }}>
            Add subject
          </button>
        </div>
        <div className="row">
          <label>
            Search subjects
            <input
              value={subjectSearch}
              onChange={(e) => setSubjectSearch(e.target.value)}
              placeholder="Code or name"
            />
          </label>
        </div>
        {detail.data.subjects.length === 0 ? (
          <p className="muted">No subjects assigned yet.</p>
        ) : filteredClassSubjects.length === 0 ? (
          <p className="muted">No subjects match this search.</p>
        ) : (
          <table>
            <thead>
              <tr>
                <th>Code</th>
                <th>Subject</th>
                <th>Coefficient</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredClassSubjects.map((s) => (
                <tr key={s.id}>
                  <td>{s.subjectCode}</td>
                  <td>{s.subjectName}</td>
                  <td>{s.coefficient}</td>
                  <td>
                    <div className="actions">
                      <button
                        type="button"
                        className="secondary"
                        onClick={() => setCoefEdit({
                          subjectId: s.subjectId,
                          name: s.subjectName,
                          coefficient: String(s.coefficient),
                        })}
                      >
                        Edit coef
                      </button>
                      <button
                        type="button"
                        className="secondary"
                        onClick={() => removeSubject.mutate(s.subjectId)}
                      >
                        Remove
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      <Modal
        open={editOpen}
        title="Edit class"
        onClose={() => setEditOpen(false)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setEditOpen(false)}>Cancel</button>
            <button type="submit" form="edit-class-form" disabled={saveClass.isPending}>Save</button>
          </>
        }
      >
        <form
          id="edit-class-form"
          className="stack"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            saveClass.mutate()
          }}
        >
          <label>Name<input value={editForm.name} onChange={(e) => setEditForm({ ...editForm, name: e.target.value })} required /></label>
          <label>
            Grade
            <select
              value={editForm.gradeLevelId || ''}
              onChange={(e) => setEditForm({ ...editForm, gradeLevelId: Number(e.target.value) })}
              required
            >
              {(grades.data ?? []).map((g) => (
                <option key={g.id} value={g.id}>{g.name}</option>
              ))}
            </select>
          </label>
          <label>
            Capacity
            <input
              type="number"
              value={editForm.capacity}
              onChange={(e) => setEditForm({ ...editForm, capacity: e.target.value })}
            />
          </label>
          <label>
            Class teacher
            <select
              value={editForm.classTeacherId}
              onChange={(e) => setEditForm({ ...editForm, classTeacherId: e.target.value ? Number(e.target.value) : '' })}
            >
              <option value="">None</option>
              {(teachers.data ?? []).map((t) => (
                <option key={t.id} value={t.id}>{t.lastName} {t.firstName}</option>
              ))}
            </select>
          </label>
          {error && <p className="error">{error}</p>}
        </form>
      </Modal>

      <Modal
        open={assignOpen}
        title="Assign subject"
        onClose={() => setAssignOpen(false)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setAssignOpen(false)}>Cancel</button>
            <button type="submit" form="assign-subject-form" disabled={assignSubject.isPending}>Assign</button>
          </>
        }
      >
        <form
          id="assign-subject-form"
          className="stack"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            assignSubject.mutate()
          }}
        >
          <label>
            Subject
            <select
              value={assignForm.subjectId || ''}
              onChange={(e) => setAssignForm({ ...assignForm, subjectId: Number(e.target.value) })}
              required
            >
              <option value="">Select…</option>
              {availableSubjects.map((s) => (
                <option key={s.id} value={s.id}>{s.code}: {s.name}</option>
              ))}
            </select>
          </label>
          <label>
            Coefficient
            <input
              type="number"
              min="1"
              step="1"
              value={assignForm.coefficient}
              onChange={(e) => setAssignForm({ ...assignForm, coefficient: e.target.value })}
              required
            />
          </label>
          {error && <p className="error">{error}</p>}
        </form>
      </Modal>

      <Modal
        open={!!coefEdit}
        title={`Edit coefficient: ${coefEdit?.name ?? ''}`}
        onClose={() => setCoefEdit(null)}
        footer={
          <>
            <button type="button" className="secondary" onClick={() => setCoefEdit(null)}>Cancel</button>
            <button type="submit" form="coef-form" disabled={updateCoef.isPending}>Save</button>
          </>
        }
      >
        {coefEdit && (
          <form
            id="coef-form"
            className="stack"
            onSubmit={(e: FormEvent) => {
              e.preventDefault()
              updateCoef.mutate()
            }}
          >
            <label>
              Coefficient
              <input
                type="number"
                min="1"
                step="1"
                value={coefEdit.coefficient}
                onChange={(e) => setCoefEdit({ ...coefEdit, coefficient: e.target.value })}
                required
              />
            </label>
            {error && <p className="error">{error}</p>}
          </form>
        )}
      </Modal>
    </>
  )
}
