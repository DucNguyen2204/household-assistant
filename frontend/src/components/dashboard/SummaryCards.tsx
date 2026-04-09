import { Card } from '@/components/ui/Card'
import { formatCurrency } from '@/lib/utils/currency'
import type { MonthlySummaryResponse } from '@/lib/types/analytics'

interface Props {
  summary: MonthlySummaryResponse
}

export function SummaryCards({ summary }: Props) {
  const cards = [
    {
      label: 'Income',
      value: formatCurrency(summary.totalIncome),
      color: 'text-emerald-600',
      bg: 'bg-emerald-50',
    },
    {
      label: 'Expenses',
      value: formatCurrency(summary.totalExpense),
      color: 'text-rose-600',
      bg: 'bg-rose-50',
    },
    {
      label: 'Net Balance',
      value: formatCurrency(summary.netBalance),
      color: summary.netBalance >= 0 ? 'text-emerald-600' : 'text-rose-600',
      bg: summary.netBalance >= 0 ? 'bg-emerald-50' : 'bg-rose-50',
    },
    {
      label: 'Savings Rate',
      value: `${summary.savingsRatePct}%`,
      color: summary.savingsRatePct >= 20 ? 'text-emerald-600' : 'text-amber-600',
      bg: summary.savingsRatePct >= 20 ? 'bg-emerald-50' : 'bg-amber-50',
    },
  ]

  return (
    <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
      {cards.map((c) => (
        <Card key={c.label} className={c.bg + ' border-0'}>
          <p className="text-xs text-slate-500 mb-1">{c.label}</p>
          <p className={`text-xl font-bold ${c.color}`}>{c.value}</p>
        </Card>
      ))}
    </div>
  )
}
