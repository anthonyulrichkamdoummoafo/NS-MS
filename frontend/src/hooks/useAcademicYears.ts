import { useEffect, useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'

export type AcademicYear = {
  id: number
  code: string
  startYear: number
  endYear: number
  label: string
  active: boolean
}

export function useAcademicYears() {
  const years = useQuery({
    queryKey: ['years'],
    queryFn: () => api<AcademicYear[]>('/api/academic-years'),
  })
  const active = useMemo(() => (years.data ?? []).find((y) => y.active) ?? (years.data ?? [])[0], [years.data])
  const [yearId, setYearId] = useState<number | ''>('')

  useEffect(() => {
    if (yearId === '' && active?.id) setYearId(active.id)
  }, [active?.id, yearId])

  return {
    years: years.data ?? [],
    yearsQuery: years,
    active,
    yearId,
    setYearId,
    effectiveYearId: yearId || active?.id || ('' as number | ''),
  }
}
