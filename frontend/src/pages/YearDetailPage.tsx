import { useNavigate, useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import { BackButton } from '../components/BackButton'

type YearDetail = {
  year: { id: number; code: string; label: string; active: boolean }
  classes: {
    id: number
    name: string
    gradeLevelName: string
    studentCount: number
    classTeacherName?: string | null
  }[]
}

export function YearDetailPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { data, isLoading } = useQuery({
    queryKey: ['year', id],
    queryFn: () => api<YearDetail>(`/api/academic-years/${id}`),
  })

  if (isLoading || !data) return <div className="panel">Loading year…</div>

  return (
    <div className="panel">
      <div className="page-nav">
        <BackButton to="/years" label="Back to academic years" />
      </div>
      <h1>{data.year.code}</h1>
      <p className="muted">{data.year.label} {data.year.active ? '· Active' : ''}</p>
      <div className="brick-grid">
        {data.classes.map((c) => (
          <button
            key={c.id}
            type="button"
            className="brick"
            onClick={() => navigate(`/classes/${c.id}`)}
          >
            <h3>{c.name}</h3>
            <div className="muted">{c.gradeLevelName}</div>
            <strong>{c.studentCount ?? 0} pupils</strong>
            <div className="muted" style={{ marginTop: '0.35rem' }}>
              {c.classTeacherName ? `Teacher: ${c.classTeacherName}` : 'No class teacher'}
            </div>
          </button>
        ))}
      </div>
    </div>
  )
}
