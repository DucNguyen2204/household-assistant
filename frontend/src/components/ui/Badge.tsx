import { cn } from '@/lib/utils/cn'

type BadgeVariant = 'info' | 'warning' | 'alert' | 'success' | 'neutral'

interface BadgeProps {
  variant?: BadgeVariant
  className?: string
  children: React.ReactNode
}

const variants: Record<BadgeVariant, string> = {
  info: 'bg-sky-100 text-sky-700',
  warning: 'bg-amber-100 text-amber-700',
  alert: 'bg-rose-100 text-rose-700',
  success: 'bg-emerald-100 text-emerald-700',
  neutral: 'bg-slate-100 text-slate-600',
}

export function Badge({ variant = 'neutral', className, children }: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center px-2 py-0.5 rounded text-xs font-medium',
        variants[variant],
        className
      )}
    >
      {children}
    </span>
  )
}

export function severityVariant(severity: 'INFO' | 'WARNING' | 'ALERT'): BadgeVariant {
  return severity === 'ALERT' ? 'alert' : severity === 'WARNING' ? 'warning' : 'info'
}
