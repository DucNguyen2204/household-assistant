import { Card } from '@/components/ui/Card'
import { formatCurrency } from '@/lib/utils/currency'
import type { GoalProgressResponse } from '@/lib/types/goal'

interface Props {
  goals: GoalProgressResponse[]
}

function ProgressRing({ pct }: { pct: number }) {
  const r = 22
  const circumference = 2 * Math.PI * r
  const offset = circumference - (Math.min(pct, 100) / 100) * circumference

  return (
    <svg width="56" height="56" className="-rotate-90">
      <circle cx="28" cy="28" r={r} fill="none" stroke="#e2e8f0" strokeWidth="4" />
      <circle
        cx="28"
        cy="28"
        r={r}
        fill="none"
        stroke="#3b82f6"
        strokeWidth="4"
        strokeDasharray={circumference}
        strokeDashoffset={offset}
        strokeLinecap="round"
      />
    </svg>
  )
}

export function GoalsSummary({ goals }: Props) {
  if (goals.length === 0) {
    return (
      <Card>
        <p className="text-sm font-semibold text-slate-700 mb-3">Goals</p>
        <p className="text-sm text-slate-400">No goals set up yet.</p>
      </Card>
    )
  }

  return (
    <Card>
      <p className="text-sm font-semibold text-slate-700 mb-4">Goals</p>
      <div className="space-y-3">
        {goals.map((g) => (
          <div key={g.id} className="flex items-center gap-3">
            <div className="relative flex-shrink-0">
              <ProgressRing pct={g.progressPct} />
              <span className="absolute inset-0 flex items-center justify-center text-xs font-bold text-slate-700">
                {g.progressPct}%
              </span>
            </div>
            <div className="min-w-0">
              <p className="text-sm font-medium text-slate-800 truncate">{g.name}</p>
              <p className="text-xs text-slate-400">
                {formatCurrency(g.currentAmount)} / {formatCurrency(g.targetAmount)}
              </p>
            </div>
          </div>
        ))}
      </div>
    </Card>
  )
}
