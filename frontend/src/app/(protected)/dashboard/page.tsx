'use client'

import { useQuery } from '@tanstack/react-query'
import { dashboardApi } from '@/lib/api/dashboard'
import { SummaryCards } from '@/components/dashboard/SummaryCards'
import { SpendingTrendChart } from '@/components/dashboard/SpendingTrendChart'
import { BudgetStatusList } from '@/components/dashboard/BudgetStatusList'
import { RecentTransactions } from '@/components/dashboard/RecentTransactions'
import { GoalsSummary } from '@/components/dashboard/GoalsSummary'
import { RecommendationsBanner } from '@/components/dashboard/RecommendationsBanner'
import { PageSpinner } from '@/components/ui/Spinner'
import { formatMonthYear } from '@/lib/utils/date'

function Skeleton() {
  return (
    <div className="space-y-6 animate-pulse">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {Array.from({ length: 4 }).map((_, i) => (
          <div key={i} className="h-20 bg-slate-200 rounded-xl" />
        ))}
      </div>
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="h-64 bg-slate-200 rounded-xl" />
        <div className="h-64 bg-slate-200 rounded-xl" />
      </div>
    </div>
  )
}

export default function DashboardPage() {
  const { data, isLoading, error } = useQuery({
    queryKey: ['dashboard'],
    queryFn: dashboardApi.get,
  })

  if (isLoading) return <Skeleton />

  if (error || !data) {
    return (
      <div className="flex items-center justify-center h-64 text-slate-500">
        Failed to load dashboard. Please refresh.
      </div>
    )
  }

  const { currentMonth, budgetStatus, recentTransactions, topRecommendations, goals } = data
  const monthLabel = formatMonthYear(currentMonth.year, currentMonth.month)

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <p className="text-sm text-slate-500">{monthLabel}</p>
      </div>

      <SummaryCards summary={currentMonth} />

      {topRecommendations.length > 0 && (
        <RecommendationsBanner recommendations={topRecommendations} />
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2">
          <SpendingTrendChart data={[]} />
        </div>
        <BudgetStatusList budgets={budgetStatus} />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2">
          <RecentTransactions transactions={recentTransactions} />
        </div>
        <GoalsSummary goals={goals} />
      </div>
    </div>
  )
}
