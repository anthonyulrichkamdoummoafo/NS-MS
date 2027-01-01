import { useQueryClient } from '@tanstack/react-query'
import { api } from './api/client'

type NewPayment = { studentId: unknown; academicYearId: unknown; feeCategoryId: unknown; amount: number; method: string; note: string }

const newKey = () =>
  Array.from(crypto.getRandomValues(new Uint8Array(16)), (b) => b.toString(16).padStart(2, '0')).join('')

// The key stays until the server confirms the save, so a retry cannot record the money twice.
export async function sendPayment(body: NewPayment) {
  const slot = `pay:${body.studentId}:${body.academicYearId}:${body.feeCategoryId}:${body.amount}`
  const requestKey = sessionStorage.getItem(slot) || newKey()
  sessionStorage.setItem(slot, requestKey)
  const post = (confirmOverpayment: boolean) =>
    api('/api/accounting/payments', {
      method: 'POST',
      body: JSON.stringify({ ...body, requestKey, confirmOverpayment }),
    })
  try {
    await post(false)
  } catch (e) {
    const message = (e as Error).message
    if (!message.startsWith('More than the balance')) throw e
    if (!window.confirm(`${message} Record it anyway?`)) throw new Error('Payment not recorded')
    await post(true)
  }
  sessionStorage.removeItem(slot)
}

export function PaymentActions({ payment, onReceipt }: {
  payment: { id: number; cancelledAt?: string | null; cancelledBy?: string | null; cancelReason?: string | null }
  onReceipt: () => void
}) {
  const client = useQueryClient()
  if (payment.cancelledAt) {
    return <span className="cancelled-note">Cancelled by {payment.cancelledBy}: {payment.cancelReason}</span>
  }
  async function cancel() {
    const reason = window.prompt('Why are you cancelling this payment?')?.trim()
    if (!reason) return
    try {
      await api(`/api/accounting/payments/${payment.id}/cancel`, { method: 'POST', body: JSON.stringify({ reason }) })
    } catch (e) {
      window.alert((e as Error).message)
    }
    await client.invalidateQueries()
  }
  return (
    <>
      <button type="button" className="secondary" onClick={onReceipt}>PDF</button>{' '}
      <button type="button" className="secondary" onClick={cancel}>Cancel payment</button>
    </>
  )
}
