import { Card } from '@/components/ui/Card'
import { formatCurrency } from '@/lib/utils/currency'
import type { BudgetStatusResponse } from '@/lib/types/budget'
import { cn } from '@/lib/utils/cn'

interface Props {
  budgets: BudgetStatusResponse[]
}

function BudgetBar({ budget }: { budget: BudgetStatusResponse }) {
  const pct = Math.min(budget.spentPercent, 100)
  const color =
    budget.alertFired
      ? 'bg-rose-500'
      : pct >= budget.monthlyLimit * 0.8
      ? 'bg-amber-400'
      : 'bg-emerald-500'

  return (
    <div>
      <div className="flex justify-between text-xs text-slate-600 mb-1">
        <span className="font-medium">{budget.categoryName}</span>
        <span>
          {formatCurrency(budget.spentAmount)} / {formatCurrency(budget.monthlyLimit)}
        </span>
      </div>
      <div className="h-1.5 bg-slate-100 rounded-full overflow-hidden">
        <div
          className={cn('h-full rounded-full transition-all', color)}
          style={{ width: `${pct}%` }}
        />
      </div>
    </div>
  )
}

export function BudgetStatusList({ budgets }: Props) {
  if (budgets.length === 0) {
    return (
      <Card>
        <p className="text-sm font-semibold text-slate-700 mb-3">Budget Status</p>
        <p className="text-sm text-slate-400">No budgets set up yet.</p>
      </Card>
    )
  }

  return (
    <Card>
      <p className="text-sm font-semibold text-slate-700 mb-4">Budget Status</p>
      <div className="space-y-3">
        {budgets.map((b) => (
          <BudgetBar key={b.budgetId} budget={b} />
        ))}
      </div>
    </Card>
  )
}
