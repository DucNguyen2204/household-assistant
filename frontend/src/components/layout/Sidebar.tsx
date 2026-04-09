'use client'

import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { useAuth } from '@/lib/context/auth-context'
import { cn } from '@/lib/utils/cn'

const NAV_GROUPS = [
  {
    label: 'Finance',
    items: [
      { href: '/dashboard', label: 'Dashboard', icon: '⬡' },
      { href: '/transactions', label: 'Transactions', icon: '↕' },
      { href: '/accounts', label: 'Accounts', icon: '◉' },
      { href: '/budgets', label: 'Budgets', icon: '◎' },
      { href: '/goals', label: 'Goals', icon: '◈' },
      { href: '/analytics', label: 'Analytics', icon: '▦' },
      { href: '/recommendations', label: 'Insights', icon: '⚡' },
      { href: '/chat', label: 'AI Chat', icon: '✦' },
    ],
  },
  {
    label: 'Household',
    items: [
      { href: '/chores', label: 'Chores', icon: '✓' },
      { href: '/calendar', label: 'Calendar', icon: '◫' },
      { href: '/shopping', label: 'Shopping', icon: '⊕' },
      { href: '/tasks', label: 'Tasks', icon: '☐' },
      { href: '/household/members', label: 'Members', icon: '◑' },
    ],
  },
  {
    label: 'You',
    items: [
      { href: '/notifications', label: 'Notifications', icon: '◈' },
      { href: '/settings/notifications', label: 'Push Settings', icon: '◯' },
    ],
  },
]

export function Sidebar() {
  const pathname = usePathname()
  const { user, logout } = useAuth()

  return (
    <aside className="hidden md:flex flex-col w-56 bg-slate-900 text-white h-screen sticky top-0">
      <div className="px-4 py-5 border-b border-slate-700">
        <span className="font-bold text-lg tracking-tight">Home</span>
        <span className="text-blue-400 font-bold text-lg">AI</span>
      </div>

      <nav className="flex-1 overflow-y-auto py-3 px-2">
        {NAV_GROUPS.map((group) => (
          <div key={group.label} className="mb-4">
            <p className="px-3 py-1 text-xs font-semibold text-slate-500 uppercase tracking-wider">
              {group.label}
            </p>
            <div className="space-y-0.5">
              {group.items.map((item) => {
                const active = pathname.startsWith(item.href)
                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    className={cn(
                      'flex items-center gap-3 px-3 py-2 rounded-lg text-sm transition-colors',
                      active
                        ? 'bg-blue-600 text-white font-medium'
                        : 'text-slate-400 hover:bg-slate-800 hover:text-white'
                    )}
                  >
                    <span className="text-base">{item.icon}</span>
                    {item.label}
                  </Link>
                )
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="px-4 py-4 border-t border-slate-700">
        <p className="text-xs text-slate-400 truncate mb-2">
          {user?.displayName ?? user?.email}
        </p>
        <button
          onClick={logout}
          className="text-xs text-slate-400 hover:text-white transition-colors"
        >
          Sign out
        </button>
      </div>
    </aside>
  )
}
