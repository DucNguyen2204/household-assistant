'use client'

import { usePathname } from 'next/navigation'

const ROUTE_TITLES: Record<string, string> = {
  '/dashboard': 'Dashboard',
  '/transactions': 'Transactions',
  '/accounts': 'Accounts',
  '/categories': 'Categories',
  '/budgets': 'Budgets',
  '/goals': 'Goals',
  '/analytics': 'Analytics',
  '/recommendations': 'Insights',
  '/chat': 'AI Chat',
}

export function TopBar() {
  const pathname = usePathname()
  const title = Object.entries(ROUTE_TITLES).find(([route]) =>
    pathname.startsWith(route)
  )?.[1] ?? 'Finance Assistant'

  return (
    <header className="h-14 bg-white border-b border-slate-200 flex items-center px-6 sticky top-0 z-10">
      <h1 className="text-base font-semibold text-slate-800">{title}</h1>
    </header>
  )
}
