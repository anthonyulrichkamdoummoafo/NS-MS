import { useMutation } from '@tanstack/react-query'
import { api } from '../api/client'

type ImportResult = { imported: number; skipped: number; payments: number; message: string }

export function ImportPage() {
  const run = useMutation({
    mutationFn: () => api<ImportResult>('/api/import/excel-pupils', { method: 'POST' }),
  })

  return (
    <div className="panel">
      <h1>Import Excel pupils</h1>
      <p className="muted">
        Imports Nursery 1 to 2 and Class 1 to 6 from the Excel folder configured on the server.
        Creates permanent student IDs, enrollments, tuition charges, and records payments from Amount columns.
      </p>
      <button type="button" onClick={() => run.mutate()} disabled={run.isPending}>
        {run.isPending ? 'Importing…' : 'Import all Excel class files'}
      </button>
      {run.data && (
        <p className="success">
          Imported {run.data.imported}, skipped {run.data.skipped}, payments {run.data.payments}. {run.data.message}
        </p>
      )}
      {run.error && <p className="error">{(run.error as Error).message}</p>}
    </div>
  )
}
