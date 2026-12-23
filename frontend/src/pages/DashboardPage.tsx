import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
  PieChart,
  Pie,
  Cell,
} from 'recharts'
import { api } from '../api/client'
import { ButtonLink } from '../components/ButtonLink'

type Stats = {
  students: number
  teachers: number
  parents: number
  classes: number
  subjects: number
  feesDue: number
  feesPaid: number
  feesBalance: number
  studentsPerClass: { name: string; count: number }[]
  paymentsByCategory: { name: string; amount: number }[]
  academicYearCode?: string
  collectionPercent: number
  unpaidPupils: number
  recentPayments: {
    id: number
    studentName: string
    studentNumber: string
    feeCategoryName: string
    amount: number
    currency: string
    paidAt: string
    method?: string
  }[]
  topClassesByBalance: { name: string; amount: number }[]
}

const COLORS = ['#1f6b4f', '#1f5f8b', '#b85c38', '#a64567', '#3d4f63', '#6b8f71']

function money(n: number) {
  return Number(n).toLocaleString()
}

export function DashboardPage() {
  const { data, isLoading } = useQuery({
    queryKey: ['dashboard'],
    queryFn: () => api<Stats>('/api/dashboard/stats'),
  })

  const [classChartFilter, setClassChartFilter] = useState('')
  const [minPupils, setMinPupils] = useState('')
  const [categoryFilter, setCategoryFilter] = useState('')
  const [balanceClassFilter, setBalanceClassFilter] = useState('')
  const [paymentSearch, setPaymentSearch] = useState('')
  const [paymentCategory, setPaymentCategory] = useState('')

  const studentsPerClass = useMemo(() => {
    if (!data) return []
    return data.studentsPerClass.filter((row) => {
      if (classChartFilter && row.name !== classChartFilter) return false
      if (minPupils && row.count < Number(minPupils)) return false
      return true
    })
  }, [data, classChartFilter, minPupils])

  const paymentsByCategory = useMemo(() => {
    if (!data) return []
    if (!categoryFilter) return data.paymentsByCategory
    return data.paymentsByCategory.filter((row) => row.name === categoryFilter)
  }, [data, categoryFilter])

  const topClasses = useMemo(() => {
    if (!data) return []
    if (!balanceClassFilter) return data.topClassesByBalance ?? []
    return (data.topClassesByBalance ?? []).filter((row) => row.name === balanceClassFilter)
  }, [data, balanceClassFilter])

  const recentPayments = useMemo(() => {
    if (!data) return []
    const q = paymentSearch.trim().toLowerCase()
    return (data.recentPayments ?? []).filter((p) => {
      if (paymentCategory && p.feeCategoryName !== paymentCategory) return false
      if (!q) return true
      return (
        p.studentName.toLowerCase().includes(q) ||
        p.studentNumber.toLowerCase().includes(q) ||
        p.feeCategoryName.toLowerCase().includes(q)
      )
    })
  }, [data, paymentSearch, paymentCategory])

  if (isLoading || !data) return <div className="panel">Loading dashboard…</div>

  const classNames = data.studentsPerClass.map((c) => c.name)
  const categoryNames = data.paymentsByCategory.map((c) => c.name)
  const unpaidClassNames = (data.topClassesByBalance ?? []).map((c) => c.name)

  return (
    <>
      <div className="panel">
        <div className="toolbar">
          <div>
            <h1>Dashboard</h1>
            <p className="muted">
              {data.academicYearCode
                ? `Live overview for ${data.academicYearCode} (present academic year).`
                : 'Live school overview.'}
            </p>
          </div>
          <div className="actions">
            <ButtonLink to="/classes">Classes</ButtonLink>
            <ButtonLink to="/students">Students</ButtonLink>
            <ButtonLink to="/accounting" variant="primary">Accounting</ButtonLink>
          </div>
        </div>

        <div className="stats-grid">
          <div className="stat-card"><span className="muted">Students</span><strong>{data.students}</strong></div>
          <div className="stat-card"><span className="muted">Teachers</span><strong>{data.teachers}</strong></div>
          <div className="stat-card"><span className="muted">Parents</span><strong>{data.parents}</strong></div>
          <div className="stat-card"><span className="muted">Classes</span><strong>{data.classes}</strong></div>
          <div className="stat-card"><span className="muted">Subjects</span><strong>{data.subjects}</strong></div>
          <div className="stat-card"><span className="muted">Unpaid pupils</span><strong>{data.unpaidPupils}</strong></div>
          <div className="stat-card"><span className="muted">Fees due</span><strong>{money(data.feesDue)} XAF</strong></div>
          <div className="stat-card"><span className="muted">Fees paid</span><strong>{money(data.feesPaid)} XAF</strong></div>
          <div className="stat-card"><span className="muted">Balance left</span><strong>{money(data.feesBalance)} XAF</strong></div>
        </div>

        <div style={{ marginTop: '1.25rem', maxWidth: 420 }}>
          <h3>Fee collection</h3>
          <p className="muted">{Number(data.collectionPercent).toLocaleString()}% collected</p>
          <div className="progress-bar" aria-label="Collection progress">
            <span style={{ width: `${Math.min(100, Number(data.collectionPercent))}%` }} />
          </div>
        </div>
      </div>

      <div className="charts">
        <div className="panel">
          <h2>Students per class</h2>
          <div className="row">
            <label>
              Class
              <select value={classChartFilter} onChange={(e) => setClassChartFilter(e.target.value)}>
                <option value="">All classes</option>
                {classNames.map((name) => <option key={name} value={name}>{name}</option>)}
              </select>
            </label>
            <label>
              Min pupils
              <input
                type="number"
                min={0}
                value={minPupils}
                onChange={(e) => setMinPupils(e.target.value)}
                placeholder="0"
              />
            </label>
          </div>
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <BarChart data={studentsPerClass}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="name" hide={studentsPerClass.length > 8} />
                <YAxis allowDecimals={false} />
                <Tooltip />
                <Bar dataKey="count" fill="var(--brand)" radius={[8, 8, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
        <div className="panel">
          <h2>Payments by category</h2>
          <div className="row">
            <label>
              Category
              <select value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
                <option value="">All categories</option>
                {categoryNames.map((name) => <option key={name} value={name}>{name}</option>)}
              </select>
            </label>
          </div>
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <PieChart>
                <Pie data={paymentsByCategory} dataKey="amount" nameKey="name" outerRadius={100} label>
                  {paymentsByCategory.map((_, i) => (
                    <Cell key={i} fill={COLORS[i % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="charts">
        <div className="panel">
          <h2>Classes with most unpaid balance</h2>
          <div className="row">
            <label>
              Class
              <select value={balanceClassFilter} onChange={(e) => setBalanceClassFilter(e.target.value)}>
                <option value="">All classes</option>
                {unpaidClassNames.map((name) => <option key={name} value={name}>{name}</option>)}
              </select>
            </label>
          </div>
          {topClasses.length === 0 ? (
            <p className="muted">No outstanding balances for this filter.</p>
          ) : (
            <div style={{ width: '100%', height: 280 }}>
              <ResponsiveContainer>
                <BarChart data={topClasses}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="name" />
                  <YAxis />
                  <Tooltip />
                  <Bar dataKey="amount" fill="#b85c38" radius={[8, 8, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
        <div className="panel">
          <h2>Recent payments</h2>
          <div className="row">
            <label>
              Search
              <input
                value={paymentSearch}
                onChange={(e) => setPaymentSearch(e.target.value)}
                placeholder="Pupil or fee"
              />
            </label>
            <label>
              Category
              <select value={paymentCategory} onChange={(e) => setPaymentCategory(e.target.value)}>
                <option value="">All</option>
                {categoryNames.map((name) => <option key={name} value={name}>{name}</option>)}
              </select>
            </label>
          </div>
          {recentPayments.length === 0 ? (
            <p className="muted">No payments match this filter.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>When</th>
                  <th>Pupil</th>
                  <th>Fee</th>
                  <th>Amount</th>
                </tr>
              </thead>
              <tbody>
                {recentPayments.map((p) => (
                  <tr key={p.id}>
                    <td>{new Date(p.paidAt).toLocaleString()}</td>
                    <td>{p.studentName}<div className="muted">{p.studentNumber}</div></td>
                    <td>{p.feeCategoryName}</td>
                    <td>{money(p.amount)} {p.currency}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <div className="actions" style={{ marginTop: '0.75rem' }}>
            <ButtonLink to="/accounting" variant="primary">Go to accounting</ButtonLink>
          </div>
        </div>
      </div>
    </>
  )
}
