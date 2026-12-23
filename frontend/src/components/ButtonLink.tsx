import type { ReactNode } from 'react'
import { Link, type LinkProps } from 'react-router-dom'

type Props = LinkProps & {
  variant?: 'primary' | 'secondary'
  children: ReactNode
}

export function ButtonLink({ variant = 'secondary', className = '', children, ...props }: Props) {
  return (
    <Link
      {...props}
      className={`btn-link ${variant === 'primary' ? 'btn-link-primary' : 'btn-link-secondary'} ${className}`.trim()}
    >
      {children}
    </Link>
  )
}
