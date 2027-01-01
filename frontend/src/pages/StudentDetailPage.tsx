import { useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { PaymentActions, sendPayment } from '../payments'
import { api } from '../api/client'
import { downloadPdf } from '../api/download'
import { BackButton } from '../components/BackButton'
import { ButtonLink } from '../components/ButtonLink'
import { useState, type FormEvent } from 'react'

type Timeline = {
  studentId: number
  studentNumber: string
  firstName: string
  lastName: string
  history: {
    academicYearCode: string
    schoolClassName: string
    status: string
    subjects: { subjectCode: string; subjectName: string; coefficient: number }[]
    teachers: { teacherNumber: string; teacherName: string; subjectName: string }[]
    results: { periodLabel: string; subjectName: string; score: number; maxScore: number; teacherName?: string }[]
  }[]
}

type Account = {
  academicYearId: number
  academicYearCode: string
  totalDue: number
  totalPaid: number
  totalBalance: number
  lines: {
    feeCategoryId: number
    feeCategoryName: string
    label?: string
    amountDue: number
    amountPaid: number
    balance: number
  }[]
  payments: {
      cancelledAt?: string | null
      cancelledBy?: string | null
      cancelReason?: string | null
    id: number
    feeCategoryName: string
    amount: number
    currency: string
    paidAt: string
    method?: string
    note?: string
  }[]
}

type Year = { id: number; code: string; active: boolean }

function money(n: number) {
  return Number(n).toLocaleString()
}

export function StudentDetailPage() {
  const { id } = useParams()
  const qc = useQueryClient()
  const years = useQuery({ queryKey: ['years'], queryFn: () => api<Year[]>('/api/academic-years') })
  const activeYear = (years.data ?? []).find((y) => y.active) ?? (years.data ?? [])[0]
  const [yearId, setYearId] = useState<number | ''>('')
  const [receiptMsg, setReceiptMsg] = useState('')
  const [payMsg, setPayMsg] = useState('')
  const [payErr, setPayErr] = useState('')
  const [pay, setPay] = useState({ feeCategoryId: 0, amount: '', method: 'CASH', note: '' })
  const effectiveYear = yearId || activeYear?.id || ''

  const timeline = useQuery({
    queryKey: ['timeline', id],
    queryFn: () => api<Timeline>(`/api/students/${id}/timeline`),
  })
  const account = useQuery({
    queryKey: ['account', id, effectiveYear],
    enabled: !!effectiveYear,
    queryFn: () => api<Account>(`/api/accounting/students/${id}/account?academicYearId=${effectiveYear}`),
  })

  const notify = useMutation({
    mutationFn: () =>
      api<{ message: string }>(`/api/students/${id}/notify-payment?academicYearId=${effectiveYear}`, {
        method: 'POST',
      }),
  })

  const recordPay = useMutation({
    networkMode: 'always', // fail at once when offline instead of waiting
    mutationFn: () =>
      sendPayment({
          studentId: Number(id),
          academicYearId: effectiveYear,
          feeCategoryId: pay.feeCategoryId,
          amount: Number(pay.amount),
          method: pay.method,
          note: pay.note,
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['account', id] })
      qc.invalidateQueries({ queryKey: ['accounts'] })
      setPayMsg('Payment recorded')
      setPayErr('')
      setPay((p) => ({ ...p, amount: '', note: '' }))
    },
    onError: (e: Error) => {
      qc.invalidateQueries({ queryKey: ['account', id] })
      setPayErr(e.message)
      setPayMsg('')
    },
  })

  function selectCategory(feeCategoryId: number) {
    const line = account.data?.lines.find((l) => l.feeCategoryId === feeCategoryId)
    const remaining = line ? Math.max(0, Number(line.balance)) : 0
    setPay((p) => ({
      ...p,
      feeCategoryId,
      amount: remaining > 0 ? String(remaining) : p.amount,
    }))
  }

  async function exportYearReceipts() {
    try {
      setReceiptMsg('')
      await downloadPdf(
        `/api/accounting/students/${id}/receipts.pdf?academicYearId=${effectiveYear}`,
        `receipts-${timeline.data?.studentNumber || id}-year-${effectiveYear}.pdf`,
      )
      setReceiptMsg('Receipt PDF downloaded')
    } catch (err) {
      setReceiptMsg(err instanceof Error ? err.message : 'Download failed')
    }
  }

  async function exportOneReceipt(paymentId: number) {
    try {
      setReceiptMsg('')
      await downloadPdf(
        `/api/accounting/payments/${paymentId}/receipt.pdf`,
        `receipt-${timeline.data?.studentNumber || id}-${paymentId}.pdf`,
      )
      setReceiptMsg('Receipt downloaded')
    } catch (err) {
      setReceiptMsg(err instanceof Error ? err.message : 'Download failed')
    }
  }

  if (timeline.isLoading || !timeline.data) return <div className="panel">Loading student…</div>
  const s = timeline.data

  return (
    <>
      <div className="panel">
        <div className="page-nav">
          <BackButton to="/students" label="Back to students" />
          <ButtonLink to="/accounting">Accounting</ButtonLink>
        </div>
        <h1>{s.lastName} {s.firstName}</h1>
        <p className="muted">Permanent ID <strong>{s.studentNumber}</strong></p>
      </div>

      <div className="panel">
        <h2>Academic history</h2>
        <p className="muted">From first class to present: subjects, teachers, results.</p>
        {s.history.map((block) => (
          <div key={block.academicYearCode} style={{ marginBottom: '1.25rem' }}>
            <h3>{block.academicYearCode} · {block.schoolClassName} · {block.status}</h3>
            <p><strong>Subjects:</strong> {block.subjects.map((x) => `${x.subjectCode} (coef ${x.coefficient})`).join(', ') || '-'}</p>
            <p><strong>Teachers:</strong> {block.teachers.map((t) => `${t.teacherNumber} ${t.teacherName}: ${t.subjectName}`).join('; ') || '-'}</p>
            <p><strong>Results:</strong></p>
            {(block.results ?? []).length === 0 ? (
              <p className="muted">No results recorded yet for this year.</p>
            ) : (
              <ul>
                {block.results.map((r, i) => (
                  <li key={i}>{r.periodLabel}: {r.subjectName} {r.score}/{r.maxScore} {r.teacherName ? `(${r.teacherName})` : ''}</li>
                ))}
              </ul>
            )}
          </div>
        ))}
      </div>

      <div className="panel">
        <h2>Fees & payments</h2>
        <div className="row">
          <label>Year
            <select value={effectiveYear} onChange={(e) => setYearId(Number(e.target.value))}>
              {(years.data ?? []).map((y) => <option key={y.id} value={y.id}>{y.code}</option>)}
            </select>
          </label>
          <button type="button" onClick={() => notify.mutate()} disabled={!effectiveYear}>
            Email payment summary to parents
          </button>
          <button type="button" className="secondary" onClick={exportYearReceipts} disabled={!effectiveYear}>
            Export year receipts (PDF)
          </button>
        </div>
        {notify.data && <p className="success">{notify.data.message}</p>}
        {notify.error && <p className="error">{(notify.error as Error).message}</p>}
        {receiptMsg && <p className={receiptMsg.toLowerCase().includes('fail') || receiptMsg.startsWith('No ') ? 'error' : 'success'}>{receiptMsg}</p>}

        {account.data && (
          <>
            <div className="stats-grid" style={{ marginTop: '1rem' }}>
              <div className="stat-card">
                <span className="muted">Total due</span>
                <strong>{money(account.data.totalDue)}</strong>
              </div>
              <div className="stat-card">
                <span className="muted">Paid</span>
                <strong>{money(account.data.totalPaid)}</strong>
              </div>
              <div className="stat-card">
                <span className="muted">Still to pay</span>
                <strong>{money(account.data.totalBalance)}</strong>
              </div>
            </div>

            <h3 style={{ marginTop: '1.25rem' }}>Fees by category</h3>
            <table>
              <thead><tr><th>Category</th><th>Due</th><th>Paid</th><th>Left</th><th></th></tr></thead>
              <tbody>
                {account.data.lines.map((l, i) => (
                  <tr key={i}>
                    <td>
                      {l.feeCategoryName}
                      {l.label ? <div className="muted">{l.label}</div> : null}
                    </td>
                    <td>{money(l.amountDue)}</td>
                    <td>{money(l.amountPaid)}</td>
                    <td><strong>{money(l.balance)}</strong></td>
                    <td>
                      <button
                        type="button"
                        className="secondary"
                        disabled={Number(l.balance) <= 0}
                        onClick={() => selectCategory(l.feeCategoryId)}
                      >
                        Pay this
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            <h3 style={{ marginTop: '1.25rem' }}>Record a payment</h3>
            <p className="muted">Choose the fee by name. The amount defaults to what is still owed.</p>
            <form
              className="stack"
              style={{ maxWidth: 480 }}
              onSubmit={(e: FormEvent) => {
                e.preventDefault()
                if (!pay.feeCategoryId) {
                  setPayErr('Select a fee category')
                  return
                }
                recordPay.mutate()
              }}
            >
              <label>
                Fee
                <select
                  value={pay.feeCategoryId || ''}
                  onChange={(e) => selectCategory(Number(e.target.value))}
                  required
                >
                  <option value="">Select fee…</option>
                  {account.data.lines.map((l) => (
                    <option key={l.feeCategoryId} value={l.feeCategoryId}>
                      {l.feeCategoryName}{l.label ? `: ${l.label}` : ''} (left {money(l.balance)})
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Amount (XAF)
                <input
                  type="number" min="0.01" step="any"
                  value={pay.amount}
                  onChange={(e) => setPay({ ...pay, amount: e.target.value })}
                  required
                />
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
                <input
                  value={pay.note}
                  onChange={(e) => setPay({ ...pay, note: e.target.value })}
                  placeholder="Optional"
                />
              </label>
              <button type="submit" disabled={recordPay.isPending}>
                {recordPay.isPending ? 'Saving…' : 'Record payment'}
              </button>
            </form>
            {payMsg && <p className="success">{payMsg}</p>}
            {payErr && <p className="error">{payErr}</p>}

            <h3 style={{ marginTop: '1.5rem' }}>Transaction history</h3>
            <p className="muted">Every payment for this pupil in {account.data.academicYearCode}.</p>
            {(account.data.payments ?? []).length === 0 ? (
              <p className="muted">No payments recorded yet for this year.</p>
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
                  {(account.data.payments ?? []).map((p) => (
                    <tr key={p.id} className={p.cancelledAt ? 'cancelled' : undefined}>
                      <td>{new Date(p.paidAt).toLocaleString()}</td>
                      <td>{p.feeCategoryName}</td>
                      <td>{money(p.amount)} {p.currency}</td>
                      <td>{p.method || '-'}</td>
                      <td>{p.note || '-'}</td>
                      <td>
                        <PaymentActions payment={p} onReceipt={() => exportOneReceipt(p.id)} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </>
        )}
      </div>
    </>
  )
}
