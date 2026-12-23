import { useNavigate } from 'react-router-dom'

type Props = {
  to?: string
  label?: string
}

export function BackButton({ to, label = 'Back' }: Props) {
  const navigate = useNavigate()
  return (
    <button
      type="button"
      className="secondary back-btn"
      onClick={() => (to ? navigate(to) : navigate(-1))}
    >
      <span className="back-icon" aria-hidden="true">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none">
          <path d="M15 18l-6-6 6-6" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </span>
      {label}
    </button>
  )
}
