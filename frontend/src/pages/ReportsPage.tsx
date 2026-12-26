import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { api } from '../api/client'

type Report = {
  month: string
  complete: boolean
  total: number
  count: number
  byClass: Record<string, number>
  byMethod: Record<string, number>
  payments: { paidAt: string; pupil: string; schoolClass: string; category: string; method: string; amount: number }[]
}

const money = (n: number) => `${Number(n).toLocaleString('en-GB')} XAF`

function Totals({ title, rows }: { title: string; rows: Record<string, number> }) {
  return (
    <>
      <h2>{title}</h2>
      <table>
        <tbody>
          {Object.entries(rows).map(([name, amount]) => (
            <tr key={name}><td>{name}</td><td>{money(amount)}</td></tr>
          ))}
        </tbody>
      </table>
    </>
  )
}

export function ReportsPage() {
  const [params, setParams] = useSearchParams()
  const month = params.get('month') || new Date().toISOString().slice(0, 7)
  const report = useQuery({
    queryKey: ['report', month],
    queryFn: () => api<Report>(`/api/accounting/reports/${month}`),
  })
  const r = report.data

  return (
    <section className="report">
      <h1>Monthly fee report</h1>
      <div className="report-controls">
        <label>
          Month
          <input type="month" value={month} onChange={(e) => e.target.value && setParams({ month: e.target.value })} />
        </label>
        <button type="button" onClick={() => window.print()} disabled={!r}>Print or save as PDF</button>
      </div>
      {report.isLoading && <p>Loading report...</p>}
      {report.isError && <p role="alert">{report.error.message}</p>}
      {r && (
        <>
          <p>
            <strong>{money(r.total)}</strong> from {r.count} payment{r.count === 1 ? '' : 's'} in {r.month}.
            {!r.complete && ' This month is not over, so these figures can still change.'}
          </p>
          {r.count > 0 && (
            <div className="table-wrap">
              <Totals title="By class" rows={r.byClass} />
              <Totals title="By payment method" rows={r.byMethod} />
              <h2>Payments</h2>
              <table>
                <thead><tr><th>Date</th><th>Pupil</th><th>Class</th><th>Category</th><th>Method</th><th>Amount</th></tr></thead>
                <tbody>
                  {r.payments.map((p, i) => (
                    <tr key={i}>
                      <td>{new Date(p.paidAt).toLocaleDateString('en-GB')}</td><td>{p.pupil}</td><td>{p.schoolClass}</td>
                      <td>{p.category}</td><td>{p.method}</td><td>{money(p.amount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </section>
  )
}
