'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { notificationsApi } from '@/lib/api/notifications'
import type { NotificationResponse } from '@/lib/types/notification'
import { cn } from '@/lib/utils/cn'

const TYPE_ICON: Record<string, string> = {
  CHORE_OVERDUE: '⚠',
  BILL_DUE: '💳',
  EVENT_REMINDER_24H: '📅',
  EVENT_REMINDER_1H: '⏰',
  BUDGET_80PCT: '📊',
  BUDGET_100PCT: '🚨',
  TASK_ASSIGNED: '✓',
  HOUSEHOLD_JOINED: '🏠',
}

function NotificationItem({ n, onRead }: { n: NotificationResponse; onRead: (id: string) => void }) {
  return (
    <div
      onClick={() => !n.read && onRead(n.id)}
      className={cn(
        'flex gap-3 p-4 rounded-lg border cursor-pointer transition-colors',
        n.read ? 'border-slate-100 bg-white opacity-60' : 'border-blue-100 bg-blue-50 hover:bg-blue-100'
      )}
    >
      <span className="text-xl flex-shrink-0 mt-0.5">{TYPE_ICON[n.type] ?? '◈'}</span>
      <div className="flex-1 min-w-0">
        <p className={cn('text-sm font-medium', !n.read && 'text-slate-900')}>{n.title}</p>
        <p className="text-sm text-slate-600 mt-0.5">{n.body}</p>
        <p className="text-xs text-slate-400 mt-1">
          {new Date(n.createdAt).toLocaleString()}
        </p>
      </div>
      {!n.read && <div className="w-2 h-2 bg-blue-500 rounded-full flex-shrink-0 mt-2" />}
    </div>
  )
}

export default function NotificationsPage() {
  const queryClient = useQueryClient()
  const [page, setPage] = useState(0)

  const { data, isLoading } = useQuery({
    queryKey: ['notifications', page],
    queryFn: () => notificationsApi.list(page, 20),
  })

  const markReadMutation = useMutation({
    mutationFn: notificationsApi.markRead,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })

  const markAllMutation = useMutation({
    mutationFn: notificationsApi.markAllRead,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })

  const notifications: NotificationResponse[] = data?.content ?? []
  const unreadCount = notifications.filter((n) => !n.read).length

  return (
    <div className="space-y-6 max-w-2xl">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Notifications</h1>
          {unreadCount > 0 && <p className="text-sm text-blue-600 mt-0.5">{unreadCount} unread</p>}
        </div>
        {unreadCount > 0 && (
          <button
            onClick={() => markAllMutation.mutate()}
            className="text-sm text-blue-600 hover:text-blue-700"
          >
            Mark all read
          </button>
        )}
      </div>

      {isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 5 }).map((_, i) => (
            <div key={i} className="h-20 bg-slate-200 rounded-lg animate-pulse" />
          ))}
        </div>
      ) : notifications.length === 0 ? (
        <div className="text-center py-12 text-slate-400">No notifications</div>
      ) : (
        <div className="space-y-2">
          {notifications.map((n) => (
            <NotificationItem key={n.id} n={n} onRead={(id) => markReadMutation.mutate(id)} />
          ))}
        </div>
      )}

      {data && data.totalPages > 1 && (
        <div className="flex justify-center gap-2">
          <button
            disabled={page === 0}
            onClick={() => setPage(page - 1)}
            className="text-sm px-3 py-1.5 border border-slate-200 rounded-lg disabled:opacity-40 hover:bg-slate-50"
          >
            Previous
          </button>
          <span className="text-sm text-slate-500 py-1.5">Page {page + 1} of {data.totalPages}</span>
          <button
            disabled={page >= data.totalPages - 1}
            onClick={() => setPage(page + 1)}
            className="text-sm px-3 py-1.5 border border-slate-200 rounded-lg disabled:opacity-40 hover:bg-slate-50"
          >
            Next
          </button>
        </div>
      )}
    </div>
  )
}
