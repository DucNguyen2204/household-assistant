'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { choresApi } from '@/lib/api/chores'
import type { ChoreAssignmentResponse } from '@/lib/types/chore'
import { cn } from '@/lib/utils/cn'

function today() {
  return new Date().toISOString().split('T')[0]
}

function AssignmentCard({ a, onComplete }: { a: ChoreAssignmentResponse; onComplete: (id: string) => void }) {
  const overdue = !a.completed && a.dueDate < today()
  return (
    <div className={cn(
      'flex items-center gap-3 p-3 rounded-lg border',
      a.completed ? 'border-green-200 bg-green-50 opacity-60' : overdue ? 'border-red-200 bg-red-50' : 'border-slate-200 bg-white'
    )}>
      <button
        disabled={a.completed}
        onClick={() => onComplete(a.id)}
        className={cn(
          'w-6 h-6 rounded-full border-2 flex items-center justify-center flex-shrink-0 transition-colors',
          a.completed ? 'border-green-400 bg-green-400 text-white' : 'border-slate-300 hover:border-blue-400'
        )}
      >
        {a.completed && <span className="text-xs">✓</span>}
      </button>
      <div className="flex-1 min-w-0">
        <p className={cn('text-sm font-medium truncate', a.completed && 'line-through text-slate-400')}>
          {a.title}
        </p>
        <p className={cn('text-xs', overdue ? 'text-red-500' : 'text-slate-500')}>
          Due {a.dueDate} {a.pointsValue > 0 && `· ${a.pointsValue} pts`}
        </p>
      </div>
    </div>
  )
}

export default function ChoresPage() {
  const queryClient = useQueryClient()
  const [filterDate, setFilterDate] = useState('')

  const { data: assignments = [], isLoading } = useQuery({
    queryKey: ['chore-assignments', filterDate],
    queryFn: () => choresApi.listAssignments(filterDate || undefined),
  })

  const completeMutation = useMutation({
    mutationFn: choresApi.complete,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['chore-assignments'] }),
  })

  const pending = assignments.filter((a) => !a.completed)
  const done = assignments.filter((a) => a.completed)

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-slate-900">Chores</h1>
        <input
          type="date"
          value={filterDate}
          onChange={(e) => setFilterDate(e.target.value)}
          className="text-sm border border-slate-200 rounded-lg px-3 py-1.5 focus:outline-none focus:ring-2 focus:ring-blue-500"
        />
      </div>

      {isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 4 }).map((_, i) => (
            <div key={i} className="h-14 bg-slate-200 rounded-lg animate-pulse" />
          ))}
        </div>
      ) : (
        <>
          <section>
            <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide mb-2">
              Todo ({pending.length})
            </h2>
            {pending.length === 0 ? (
              <p className="text-sm text-slate-400 py-4 text-center">All caught up!</p>
            ) : (
              <div className="space-y-2">
                {pending.map((a) => (
                  <AssignmentCard
                    key={a.id}
                    a={a}
                    onComplete={(id) => completeMutation.mutate(id)}
                  />
                ))}
              </div>
            )}
          </section>

          {done.length > 0 && (
            <section>
              <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide mb-2">
                Done today ({done.length})
              </h2>
              <div className="space-y-2">
                {done.map((a) => (
                  <AssignmentCard key={a.id} a={a} onComplete={() => {}} />
                ))}
              </div>
            </section>
          )}
        </>
      )}
    </div>
  )
}
