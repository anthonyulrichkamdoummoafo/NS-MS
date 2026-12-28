import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'

type Fees = {
  newFee: number
  oldFee: number | null
  pupils: { id: number; studentNumber: string; name: string; old: boolean }[]
}

const money = (n: number) => `${Number(n).toLocaleString('en-GB')} XAF`

export function OldPupilFees({ classId }: { classId: string | number }) {
  const client = useQueryClient()
  const fees = useQuery({
    queryKey: ['old-fees', String(classId)],
    queryFn: () => api<Fees>(`/api/accounting/old-fees/${classId}`),
  })
  const [draftFee, setDraftFee] = useState<string | null>(null)
  const [draftOld, setDraftOld] = useState<number[] | null>(null)
  const data = fees.data
  const fee = draftFee ?? String(data?.oldFee ?? '')
  const old = draftOld ?? data?.pupils.filter((p) => p.old).map((p) => p.id) ?? []

  const save = useMutation({
    mutationFn: () =>
      api<Fees>(`/api/accounting/old-fees/${classId}`, {
        method: 'PUT',
        body: JSON.stringify({ oldFee: fee === '' ? null : Number(fee), oldPupilIds: old }),
      }),
    onSuccess: async () => {
      await client.invalidateQueries()
      setDraftFee(null)
      setDraftOld(null)
    },
  })

  if (!data) return null
  return (
    <div className="panel">
      <h2>New and Old pupil fees</h2>
      <p className="muted">
        New pupils pay the school fee of this class, {money(data.newFee)}. Tick the Old pupils and set their fee.
      </p>
      <label>
        Old pupil fee (XAF)
        <input type="number" min="0" step="any" value={fee} onChange={(e) => setDraftFee(e.target.value)} />
      </label>
      {data.pupils.map((p) => {
        const isOld = old.includes(p.id)
        return (
          <label key={p.id} className="old-row">
            <input
              type="checkbox"
              checked={isOld}
              onChange={() => setDraftOld(isOld ? old.filter((i) => i !== p.id) : [...old, p.id])}
            />
            <span>{p.name} ({p.studentNumber})</span>
            <span>{isOld ? 'Old' : 'New'}: {money(isOld && fee !== '' ? Number(fee) : data.newFee)}</span>
          </label>
        )
      })}
      <button type="button" onClick={() => save.mutate()} disabled={save.isPending}>Save New and Old fees</button>
      {save.isSuccess && <p className="success">Saved</p>}
      {save.isError && <p role="alert">{save.error.message}</p>}
    </div>
  )
}
