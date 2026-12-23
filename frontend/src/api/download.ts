import { apiUrl, getToken } from './client'

export async function downloadPdf(path: string, filename: string) {
  const res = await fetch(apiUrl(path), {
    headers: {
      Authorization: `Bearer ${getToken() ?? ''}`,
    },
  })
  if (!res.ok) {
    let message = res.statusText
    try {
      const body = await res.json()
      message = body.detail || body.message || message
    } catch {
      /* ignore */
    }
    throw new Error(message)
  }
  const blob = await res.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}
