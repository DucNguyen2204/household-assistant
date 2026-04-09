'use client'

import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  Legend,
} from 'recharts'
import { formatCompact } from '@/lib/utils/currency'
import { formatMonthYear } from '@/lib/utils/date'
import type { TrendPoint } from '@/lib/types/analytics'
import { Card } from '@/components/ui/Card'

interface Props {
  data: TrendPoint[]
}

interface ChartPoint {
  label: string
  income: number
  expense: number
}

export function SpendingTrendChart({ data }: Props) {
  const chartData: ChartPoint[] = data.map((p) => ({
    label: formatMonthYear(p.year, p.month),
    income: p.income,
    expense: p.expense,
  }))

  return (
    <Card>
      <p className="text-sm font-semibold text-slate-700 mb-4">Spending Trend</p>
      <ResponsiveContainer width="100%" height={220}>
        <LineChart data={chartData} margin={{ top: 4, right: 8, bottom: 0, left: 0 }}>
          <XAxis
            dataKey="label"
            tick={{ fontSize: 11, fill: '#94a3b8' }}
            axisLine={false}
            tickLine={false}
          />
          <YAxis
            tickFormatter={(v) => formatCompact(v as number)}
            tick={{ fontSize: 11, fill: '#94a3b8' }}
            axisLine={false}
            tickLine={false}
            width={56}
          />
          <Tooltip
            formatter={(value: number) => formatCompact(value)}
            contentStyle={{ fontSize: 12, borderRadius: 8 }}
          />
          <Legend wrapperStyle={{ fontSize: 12 }} />
          <Line
            type="monotone"
            dataKey="income"
            stroke="#10b981"
            strokeWidth={2}
            dot={false}
            name="Income"
          />
          <Line
            type="monotone"
            dataKey="expense"
            stroke="#f43f5e"
            strokeWidth={2}
            dot={false}
            name="Expense"
          />
        </LineChart>
      </ResponsiveContainer>
    </Card>
  )
}
