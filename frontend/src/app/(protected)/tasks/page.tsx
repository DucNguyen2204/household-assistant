'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { tasksApi } from '@/lib/api/shopping'
import type { TaskResponse } from '@/lib/types/shopping'
import { cn } from '@/lib/utils/cn'

function TaskCard({ task, onComplete, onDelete }: {
  task: TaskResponse
  onComplete: (id: string) => void
  onDelete: (id: string) => void
}) {
  const overdue = !task.completed && task.dueDate && task.dueDate < new Date().toISOString().split('T')[0]
  return (
    <div className={cn(
      'p-3 rounded-lg border',
      task.completed ? 'border-green-200 bg-green-50 opacity-60' : overdue ? 'border-red-200 bg-red-50' : 'border-slate-200 bg-white'
    )}>
      <div className="flex items-start gap-3">
        <button
          disabled={task.completed}
          onClick={() => onComplete(task.id)}
          className={cn(
            'mt-0.5 w-5 h-5 rounded border-2 flex items-center justify-center flex-shrink-0 transition-colors',
            task.completed ? 'border-green-400 bg-green-400 text-white' : 'border-slate-300 hover:border-blue-400'
          )}
        >
          {task.completed && <span className="text-xs text-white">✓</span>}
        </button>
        <div className="flex-1 min-w-0">
          <p className={cn('text-sm font-medium', task.completed && 'line-through text-slate-400')}>
            {task.title}
          </p>
          {task.description && <p className="text-xs text-slate-500 mt-0.5 truncate">{task.description}</p>}
          <div className="flex gap-2 mt-1 text-xs text-slate-400">
            {task.dueDate && <span className={cn(overdue && 'text-red-500')}>Due {task.dueDate}</span>}
            {task.assignedToUserId && <span>Assigned</span>}
          </div>
        </div>
        <button onClick={() => onDelete(task.id)} className="text-xs text-slate-300 hover:text-red-400 flex-shrink-0">✕</button>
      </div>
    </div>
  )
}

function AddTaskForm({ onSave, onCancel }: { onSave: (data: { title: string; description?: string; dueDate?: string }) => void; onCancel: () => void }) {
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [dueDate, setDueDate] = useState('')

  function submit(e: React.FormEvent) {
    e.preventDefault()
    if (!title.trim()) return
    onSave({ title: title.trim(), description: description || undefined, dueDate: dueDate || undefined })
  }

  return (
    <form onSubmit={submit} className="p-4 bg-white rounded-xl border border-slate-200 space-y-3">
      <input
        autoFocus type="text" placeholder="Task title" value={title} onChange={(e) => setTitle(e.target.value)} required
        className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
      />
      <input
        type="text" placeholder="Description (optional)" value={description} onChange={(e) => setDescription(e.target.value)}
        className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
      />
      <input
        type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)}
        className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
      />
      <div className="flex gap-2 justify-end">
        <button type="button" onClick={onCancel} className="text-sm text-slate-500 px-3 py-1.5">Cancel</button>
        <button type="submit" className="text-sm bg-blue-600 text-white px-4 py-1.5 rounded-lg hover:bg-blue-700">Add Task</button>
      </div>
    </form>
  )
}

export default function TasksPage() {
  const queryClient = useQueryClient()
  const [showForm, setShowForm] = useState(false)

  const { data: tasks = [], isLoading } = useQuery({
    queryKey: ['household-tasks'],
    queryFn: tasksApi.list,
  })

  const createMutation = useMutation({
    mutationFn: tasksApi.create,
    onSuccess: () => { queryClient.invalidateQueries({ queryKey: ['household-tasks'] }); setShowForm(false) },
  })

  const completeMutation = useMutation({
    mutationFn: tasksApi.complete,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['household-tasks'] }),
  })

  const deleteMutation = useMutation({
    mutationFn: tasksApi.remove,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['household-tasks'] }),
  })

  const pending = tasks.filter((t) => !t.completed)
  const done = tasks.filter((t) => t.completed)

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-slate-900">Tasks</h1>
        <button
          onClick={() => setShowForm(true)}
          className="text-sm bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700 transition-colors"
        >
          + Task
        </button>
      </div>

      {showForm && <AddTaskForm onSave={(data) => createMutation.mutate(data)} onCancel={() => setShowForm(false)} />}

      {isLoading ? (
        <div className="space-y-2">{Array.from({ length: 4 }).map((_, i) => <div key={i} className="h-14 bg-slate-200 rounded-lg animate-pulse" />)}</div>
      ) : (
        <>
          <section>
            <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide mb-2">Pending ({pending.length})</h2>
            {pending.length === 0 ? (
              <p className="text-sm text-slate-400 py-4 text-center">No pending tasks</p>
            ) : (
              <div className="space-y-2">
                {pending.map((t) => (
                  <TaskCard key={t.id} task={t} onComplete={(id) => completeMutation.mutate(id)} onDelete={(id) => deleteMutation.mutate(id)} />
                ))}
              </div>
            )}
          </section>
          {done.length > 0 && (
            <section>
              <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide mb-2">Completed ({done.length})</h2>
              <div className="space-y-2">
                {done.map((t) => <TaskCard key={t.id} task={t} onComplete={() => {}} onDelete={(id) => deleteMutation.mutate(id)} />)}
              </div>
            </section>
          )}
        </>
      )}
    </div>
  )
}
