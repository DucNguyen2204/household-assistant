'use client'

import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { analyticsApi } from '@/lib/api/analytics'
import { Card } from '@/components/ui/Card'
import { PageSpinner } from '@/components/ui/Spinner'
import { formatCurrency } from '@/lib/utils/currency'
import { formatMonthYear } from '@/lib/utils/date'
import { currentYearMonth } from '@/lib/utils/date'
import {
  LineChart, Line, AreaChart, Area, PieChart, Pie, Cell,
  XAxis, YAxis, Tooltip, ResponsiveContainer, Legend,
} from 'recharts'

const PIE_COLORS = ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899']

export default function AnalyticsPage() {
  const { year, month } = currentYearMonth()
  const [selYear, setSelYear] = useState(year)
  const [selMonth, setSelMonth] = useState(month)
  const [trendMonths, setTrendMonths] = useState(6)

  const { data: summary, isLoading: loadSummary } = useQuery({
    queryKey: ['analytics', 'summary', selYear, selMonth],
    queryFn: () => analyticsApi.summary(selYear, selMonth),
  })

  const { data: trends, isLoading: loadTrends } = useQuery({
    queryKey: ['analytics', 'trends', trendMonths],
    queryFn: () => analyticsApi.trends(trendMonths),
  })

  const { data: breakdown, isLoading: loadBreakdown } = useQuery({
    queryKey: ['analytics', 'breakdown', selYear, selMonth],
    queryFn: () => analyticsApi.breakdown(selYear, selMonth),
  })

  const { data: netWorth, isLoading: loadNetWorth } = useQuery({
    queryKey: ['analytics', 'netWorth', 12],
    queryFn: () => analyticsApi.netWorth(12),
  })

  const trendChartData = (trends?.data ?? []).map((p) => ({
    label: formatMonthYear(p.year, p.month),
    income: p.income,
    expense: p.expense,
  }))

  const netWorthData = (netWorth?.history ?? []).map((p) => ({
    label: formatMonthYear(p.year, p.month),
    value: p.netWorth,
  }))

  const MONTHS = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec']

  return (
    <div className="space-y-6">
      {/* Period selector */}
      <Card padding="sm">
        <div className="flex flex-wrap gap-3 items-center">
          <label className="text-sm text-slate-600">Period:</label>
          <select value={selYear} onChange={(e) => setSelYear(Number(e.target.value))} className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm">
            {[2024, 2025, 2026].map((y) => <option key={y} value={y}>{y}</option>)}
          </select>
          <select value={selMonth} onChange={(e) => setSelMonth(Number(e.target.value))} className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm">
            {MONTHS.map((m, i) => <option key={i} value={i + 1}>{m}</option>)}
          </select>
          <label className="text-sm text-slate-600 ml-4">Trend:</label>
          <select value={trendMonths} onChange={(e) => setTrendMonths(Number(e.target.value))} className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm">
            <option value={3}>3 months</option>
            <option value={6}>6 months</option>
            <option value={12}>12 months</option>
          </select>
        </div>
      </Card>

      {/* Summary row */}
      {loadSummary ? <div className="grid grid-cols-4 gap-4 animate-pulse">{Array.from({length:4}).map((_,i)=><div key={i} className="h-20 bg-slate-200 rounded-xl"/>)}</div> : summary && (
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          {[
            { label: 'Income', value: formatCurrency(summary.totalIncome), color: 'text-emerald-600' },
            { label: 'Expenses', value: formatCurrency(summary.totalExpense), color: 'text-rose-600' },
            { label: 'Net', value: formatCurrency(summary.netBalance), color: summary.netBalance >= 0 ? 'text-emerald-600' : 'text-rose-600' },
            { label: 'Savings Rate', value: `${summary.savingsRatePct}%`, color: summary.savingsRatePct >= 20 ? 'text-emerald-600' : 'text-amber-600' },
          ].map((c) => (
            <Card key={c.label} className="bg-slate-50 border-0">
              <p className="text-xs text-slate-500">{c.label}</p>
              <p className={`text-xl font-bold ${c.color}`}>{c.value}</p>
            </Card>
          ))}
        </div>
      )}

      {/* Spending trend */}
      <Card>
        <p className="text-sm font-semibold text-slate-700 mb-4">Spending Trend</p>
        {loadTrends ? <div className="h-48 animate-pulse bg-slate-100 rounded-lg" /> : (
          <ResponsiveContainer width="100%" height={220}>
            <LineChart data={trendChartData}>
              <XAxis dataKey="label" tick={{ fontSize: 11, fill: '#94a3b8' }} axisLine={false} tickLine={false} />
              <YAxis tickFormatter={(v) => formatCurrency(v as number).replace('₫', '').trim()} tick={{ fontSize: 11, fill: '#94a3b8' }} axisLine={false} tickLine={false} width={80} />
              <Tooltip formatter={(v: number) => formatCurrency(v)} contentStyle={{ fontSize: 12, borderRadius: 8 }} />
              <Legend wrapperStyle={{ fontSize: 12 }} />
              <Line type="monotone" dataKey="income" stroke="#10b981" strokeWidth={2} dot={false} name="Income" />
              <Line type="monotone" dataKey="expense" stroke="#f43f5e" strokeWidth={2} dot={false} name="Expense" />
            </LineChart>
          </ResponsiveContainer>
        )}
      </Card>

      {/* Breakdown + Net Worth */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card>
          <p className="text-sm font-semibold text-slate-700 mb-4">Expense Breakdown</p>
          {loadBreakdown ? <div className="h-48 animate-pulse bg-slate-100 rounded-lg" /> : (
            <ResponsiveContainer width="100%" height={200}>
              <PieChart>
                <Pie data={breakdown?.expense ?? []} dataKey="amount" nameKey="categoryName" cx="50%" cy="50%" outerRadius={80} label={({ categoryName, percentage }) => `${categoryName} ${percentage}%`} labelLine={false}>
                  {(breakdown?.expense ?? []).map((_, i) => <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />)}
                </Pie>
                <Tooltip formatter={(v: number) => formatCurrency(v)} />
              </PieChart>
            </ResponsiveContainer>
          )}
        </Card>

        <Card>
          <p className="text-sm font-semibold text-slate-700 mb-2">Net Worth History</p>
          {netWorth && <p className="text-2xl font-bold text-slate-800 mb-4">{formatCurrency(netWorth.currentNetWorth)}</p>}
          {loadNetWorth ? <div className="h-40 animate-pulse bg-slate-100 rounded-lg" /> : (
            <ResponsiveContainer width="100%" height={160}>
              <AreaChart data={netWorthData}>
                <XAxis dataKey="label" tick={{ fontSize: 10, fill: '#94a3b8' }} axisLine={false} tickLine={false} />
                <YAxis tick={{ fontSize: 10, fill: '#94a3b8' }} axisLine={false} tickLine={false} width={80} tickFormatter={(v) => formatCurrency(v as number).replace('₫', '').trim()} />
                <Tooltip formatter={(v: number) => formatCurrency(v)} contentStyle={{ fontSize: 12, borderRadius: 8 }} />
                <Area type="monotone" dataKey="value" stroke="#3b82f6" fill="#eff6ff" strokeWidth={2} name="Net Worth" />
              </AreaChart>
            </ResponsiveContainer>
          )}
        </Card>
      </div>
    </div>
  )
}
