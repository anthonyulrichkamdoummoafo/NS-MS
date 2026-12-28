import { useMemo, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { downloadPdf } from '../api/download'
import { ButtonLink } from '../components/ButtonLink'
import { Modal } from '../components/Modal'
import { useAcademicYears } from '../hooks/useAcademicYears'
import type { SchoolClass } from '../api/types'

type Category = { id: number; code: string; name: string }
type Payment = {
  id: number
  feeCategoryName: string
  amount: number
  currency: string
  paidAt: string
  method?: string
  note?: string
}
type Account = {
  studentId: number
  studentNumber: string
  studentName: string
  schoolClassId?: number
  schoolClassName?: string
  totalDue: number
  totalPaid: number
  totalBalance: number
  lines: {
    feeCategoryId: number
    feeCategoryName: string
    feeCategoryCode: string
    label?: string
    amountDue: number
    amountPaid: number
    balance: number
  }[]
  payments: Payment[]
}

type FeesMode = 'view' | 'edit' | null

function money(n: number) {
  return Number(n).toLocaleString()
}

export function AccountingPage() {
  const qc = useQueryClient()
  const { years, yearId, setYearId, effectiveYearId: effectiveYear } = useAcademicYears()
  const categories = useQuery({ queryKey: ['fee-cats'], queryFn: () => api<Category[]>('/api/accounting/categories') })

  const [classId, setClassId] = useState<number | ''>('')
  const [studentId, setStudentId] = useState<number | ''>('')
  const [feesMode, setFeesMode] = useState<FeesMode>(null)
  const [nameFilter, setNameFilter] = useState('')
  const [balanceOnly, setBalanceOnly] = useState(false)
  const [feeCategoryFilter, setFeeCategoryFilter] = useState<number | ''>('')

  const classes = useQuery({
    queryKey: ['classes', effectiveYear],
    enabled: !!effectiveYear,
    queryFn: () => api<SchoolClass[]>(`/api/classes?academicYearId=${effectiveYear}`),
  })

  const accounts = useQuery({
    queryKey: ['accounts', effectiveYear],
    enabled: !!effectiveYear,
    queryFn: () => api<Account[]>(`/api/accounting/accounts?academicYearId=${effectiveYear}`),
  })

  const filteredAccounts = useMemo(() => {
    let list = accounts.data ?? []
    if (classId) list = list.filter((a) => a.schoolClassId === classId)
    const q = nameFilter.trim().toLowerCase()
    if (q) {
      list = list.filter(
        (a) =>
          a.studentName.toLowerCase().includes(q) ||
          a.studentNumber.toLowerCase().includes(q),
      )
    }
    if (balanceOnly) list = list.filter((a) => Number(a.totalBalance) > 0)
    if (feeCategoryFilter) {
      list = list.filter((a) =>
        a.lines.some((l) => l.feeCategoryId === feeCategoryFilter && Number(l.balance) > 0),
      )
    }
    return [...list].sort((a, b) => a.studentName.localeCompare(b.studentName))
  }, [accounts.data, classId, nameFilter, balanceOnly, feeCategoryFilter])

  const selectedDetail = useQuery({
    queryKey: ['account', studentId, effectiveYear],
    enabled: !!studentId && !!effectiveYear && feesMode !== null,
    queryFn: () => api<Account>(`/api/accounting/students/${studentId}/account?academicYearId=${effectiveYear}`),
  })

  const overview = (accounts.data ?? []).find((a) => a.studentId === studentId) ?? null
  const detail = selectedDetail.data ?? overview

  const [pay, setPay] = useState({ feeCategoryId: 0, amount: '', method: 'CASH', note: '' })
  const [charge, setCharge] = useState({ feeCategoryId: 0, amount: '', label: '' })
  const [msg, setMsg] = useState('')
  const [err, setErr] = useState('')

  function openFees(id: number, mode: 'view' | 'edit') {
    setStudentId(id)
    setFeesMode(mode)
    setMsg('')
    setErr('')
    setPay({ feeCategoryId: 0, amount: '', method: 'CASH', note: '' })
    setCharge({ feeCategoryId: 0, amount: '', label: '' })
  }

  function closeFees() {
    setFeesMode(null)
    setStudentId('')
    setMsg('')
    setErr('')
  }

  function onClassChange(next: number | '') {
    setClassId(next)
    closeFees()
  }

  function onYearChange(next: number) {
    setYearId(next)
    setClassId('')
    closeFees()
  }

  const recordPay = useMutation({
    mutationFn: () =>
      api('/api/accounting/payments', {
        method: 'POST',
        body: JSON.stringify({
          studentId,
          academicYearId: effectiveYear,
          feeCategoryId: pay.feeCategoryId,
          amount: Number(pay.amount),
          method: pay.method,
          note: pay.note,
        }),
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['accounts'] })
      qc.invalidateQueries({ queryKey: ['account', studentId] })
      setMsg('Payment recorded')
      setErr('')
      setPay((p) => ({ ...p, amount: '', note: '' }))
    },
    onError: (e: Error) => setErr(e.message),
  })

  const addCharge = useMutation({
    mutationFn: () => {
      const p = new URLSearchParams({
        studentId: String(studentId),
        academicYearId: String(effectiveYear),
        feeCategoryId: String(charge.feeCategoryId),
        amount: charge.amount,
      })
      if (charge.label) p.set('label', charge.label)
      return api(`/api/accounting/charges?${p}`, { method: 'POST' })
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['accounts'] })
      qc.invalidateQueries({ queryKey: ['account', studentId] })
      setMsg('Charge added')
      setErr('')
      setCharge({ feeCategoryId: 0, amount: '', label: '' })
    },
    onError: (e: Error) => setErr(e.message),
  })

  function selectCategoryForPay(feeCategoryId: number) {
    const line = detail?.lines.find((l) => l.feeCategoryId === feeCategoryId)
    const remaining = line ? Math.max(0, Number(line.balance)) : 0
    setPay((p) => ({
      ...p,
      feeCategoryId,
      amount: remaining > 0 ? String(remaining) : p.amount,
    }))
  }

  const canEdit = feesMode === 'edit'

  return (
    <>
      <div className="panel">
        <h1>Accounting</h1>
        <p className="muted">
          Present year is selected by default. Use View / Edit / Open fees popups for each pupil.
        </p>
        <div className="row">
          <label>
            Academic year
            <select value={yearId || effectiveYear} onChange={(e) => onYearChange(Number(e.target.value))}>
              {years.map((y) => (
                <option key={y.id} value={y.id}>{y.code}{y.active ? ' (present)' : ''}</option>
              ))}
            </select>
          </label>
          <label>
            Class
            <select
              value={classId}
              onChange={(e) => onClassChange(e.target.value ? Number(e.target.value) : '')}
            >
              <option value="">All classes</option>
              {(classes.data ?? []).map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </label>
          <label>
            Find by name / pupil ID
            <input
              value={nameFilter}
              onChange={(e) => setNameFilter(e.target.value)}
              placeholder="e.g. Nguifo or 01P126"
            />
          </label>
          <label>
            Fee category still owed
            <select
              value={feeCategoryFilter}
              onChange={(e) => setFeeCategoryFilter(e.target.value ? Number(e.target.value) : '')}
            >
              <option value="">Any</option>
              {(categories.data ?? []).map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </label>
          <label>
            Balance filter
            <select
              value={balanceOnly ? 'due' : 'all'}
              onChange={(e) => setBalanceOnly(e.target.value === 'due')}
            >
              <option value="all">All pupils</option>
              <option value="due">Outstanding only</option>
            </select>
          </label>
        </div>
      </div>

      <div className="panel">
        <h2>Pupil balances</h2>
        <p className="muted">{filteredAccounts.length} pupil{filteredAccounts.length === 1 ? '' : 's'} match the filters.</p>
        <table>
          <thead>
            <tr>
              <th>Pupil</th>
              <th>Class</th>
              <th>Due</th>
              <th>Paid</th>
              <th>Left</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {filteredAccounts.map((a) => (
              <tr key={a.studentId}>
                <td>
                  <strong>{a.studentName}</strong>
                  <div className="muted">{a.studentNumber}</div>
                </td>
                <td>{a.schoolClassName || '-'}</td>
                <td>{money(a.totalDue)}</td>
                <td>{money(a.totalPaid)}</td>
                <td><strong>{money(a.totalBalance)}</strong></td>
                <td>
                  <div className="actions">
                    <button type="button" className="secondary" onClick={() => openFees(a.studentId, 'view')}>
                      View
                    </button>
                    <button type="button" className="secondary" onClick={() => openFees(a.studentId, 'edit')}>
                      Edit
                    </button>
                    <button type="button" onClick={() => openFees(a.studentId, 'edit')}>
                      Open fees
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={feesMode !== null && !!detail}
        title={
          detail
            ? `${feesMode === 'view' ? 'Fees (read)' : 'Fees (edit)'}: ${detail.studentName}`
            : 'Fees'
        }
        onClose={closeFees}
        wide
        footer={
          <>
            {feesMode === 'view' && detail && (
              <button type="button" onClick={() => setFeesMode('edit')}>Edit fees</button>
            )}
            <button type="button" className="secondary" onClick={closeFees}>Close</button>
          </>
        }
      >
        {!detail ? (
          <p className="muted">Loading…</p>
        ) : (
          <div className="stack">
            <p className="muted">
              Pupil ID <strong>{detail.studentNumber}</strong>
              {detail.schoolClassName ? ` · ${detail.schoolClassName}` : ''}
            </p>
            <div className="actions">
              <ButtonLink to={`/students/${detail.studentId}`}>Full pupil file</ButtonLink>
              <button
                type="button"
                className="secondary"
                onClick={() =>
                  downloadPdf(
                    `/api/accounting/students/${detail.studentId}/receipts.pdf?academicYearId=${effectiveYear}`,
                    `receipts-${detail.studentNumber}.pdf`,
                  )
                }
              >
                Receipts PDF
              </button>
            </div>

            <div className="stats-grid">
              <div className="stat-card"><span className="muted">Total due</span><strong>{money(detail.totalDue)}</strong></div>
              <div className="stat-card"><span className="muted">Already paid</span><strong>{money(detail.totalPaid)}</strong></div>
              <div className="stat-card"><span className="muted">Still to pay</span><strong>{money(detail.totalBalance)}</strong></div>
            </div>

            <h3>Fees by category</h3>
            <table>
              <thead>
                <tr>
                  <th>Fee</th>
                  <th>Due</th>
                  <th>Paid</th>
                  <th>Left</th>
                  {canEdit && <th></th>}
                </tr>
              </thead>
              <tbody>
                {detail.lines.map((l) => (
                  <tr key={`${l.feeCategoryId}-${l.label || ''}`}>
                    <td>
                      {l.feeCategoryName}
                      {l.label ? <div className="muted">{l.label}</div> : null}
                    </td>
                    <td>{money(l.amountDue)}</td>
                    <td>{money(l.amountPaid)}</td>
                    <td><strong>{money(l.balance)}</strong></td>
                    {canEdit && (
                      <td>
                        <button
                          type="button"
                          className="secondary"
                          disabled={Number(l.balance) <= 0}
                          onClick={() => selectCategoryForPay(l.feeCategoryId)}
                        >
                          Pay this
                        </button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>

            {canEdit && (
              <>
                <h3>Record payment</h3>
                <form
                  className="stack"
                  onSubmit={(e: FormEvent) => {
                    e.preventDefault()
                    if (!pay.feeCategoryId) {
                      setErr('Choose a fee category')
                      return
                    }
                    recordPay.mutate()
                  }}
                >
                  <label>
                    Fee category
                    <select
                      value={pay.feeCategoryId || ''}
                      onChange={(e) => selectCategoryForPay(Number(e.target.value))}
                      required
                    >
                      <option value="">Select fee…</option>
                      {detail.lines.map((l) => (
                        <option key={l.feeCategoryId} value={l.feeCategoryId}>
                          {l.feeCategoryName}{l.label ? `: ${l.label}` : ''} (left {money(l.balance)})
                        </option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Amount
                    <input type="number" min="0.01" step="any" value={pay.amount} onChange={(e) => setPay({ ...pay, amount: e.target.value })} required />
                  </label>
                  <label>
                    Method
                    <select value={pay.method} onChange={(e) => setPay({ ...pay, method: e.target.value })}>
                      <option value="CASH">Cash</option>
                      <option value="MOBILE_MONEY">Mobile money</option>
                      <option value="BANK">Bank transfer</option>
                      <option value="CHEQUE">Cheque</option>
                      <option value="OTHER">Other</option>
                    </select>
                  </label>
                  <label>
                    Note
                    <input value={pay.note} onChange={(e) => setPay({ ...pay, note: e.target.value })} />
                  </label>
                  <button type="submit" disabled={recordPay.isPending}>
                    {recordPay.isPending ? 'Saving…' : 'Record payment'}
                  </button>
                </form>

                <h3>Add extra charge</h3>
                <form
                  className="row"
                  onSubmit={(e: FormEvent) => {
                    e.preventDefault()
                    addCharge.mutate()
                  }}
                >
                  <label>
                    Category
                    <select
                      value={charge.feeCategoryId || ''}
                      onChange={(e) => setCharge({ ...charge, feeCategoryId: Number(e.target.value) })}
                      required
                    >
                      <option value="">Select…</option>
                      {(categories.data ?? []).map((c) => (
                        <option key={c.id} value={c.id}>{c.name}</option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Amount
                    <input type="number" min="0.01" step="any" value={charge.amount} onChange={(e) => setCharge({ ...charge, amount: e.target.value })} required />
                  </label>
                  <label>
                    Label
                    <input value={charge.label} onChange={(e) => setCharge({ ...charge, label: e.target.value })} />
                  </label>
                  <button type="submit" disabled={addCharge.isPending}>Add charge</button>
                </form>
              </>
            )}

            {msg && <p className="success">{msg}</p>}
            {err && <p className="error">{err}</p>}

            <h3>Transaction history</h3>
            {(detail.payments ?? []).length === 0 ? (
              <p className="muted">No payments yet for this year.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Fee</th>
                    <th>Amount</th>
                    <th>Method</th>
                    <th>Note</th>
                    <th>Receipt</th>
                  </tr>
                </thead>
                <tbody>
                  {(detail.payments ?? []).map((p) => (
                    <tr key={p.id}>
                      <td>{new Date(p.paidAt).toLocaleString()}</td>
                      <td>{p.feeCategoryName}</td>
                      <td>{money(p.amount)} {p.currency}</td>
                      <td>{p.method || '-'}</td>
                      <td>{p.note || '-'}</td>
                      <td>
                        <button
                          type="button"
                          className="secondary"
                          onClick={() =>
                            downloadPdf(
                              `/api/accounting/payments/${p.id}/receipt.pdf`,
                              `receipt-${detail.studentNumber}-${p.id}.pdf`,
                            )
                          }
                        >
                          PDF
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        )}
      </Modal>
    </>
  )
}
