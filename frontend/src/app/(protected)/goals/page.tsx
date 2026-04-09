'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { goalsApi } from '@/lib/api/goals'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Badge } from '@/components/ui/Badge'
import { Modal } from '@/components/ui/Modal'
import { PageSpinner } from '@/components/ui/Spinner'
import { formatCurrency } from '@/lib/utils/currency'
import { formatDate } from '@/lib/utils/date'
import type { GoalProgressResponse } from '@/lib/types/goal'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'

const goalSchema = z.object({
  name: z.string().min(1, 'Name is required'),
  description: z.string().optional(),
  targetAmount: z.coerce.number().positive('Target amount must be positive'),
  targetDate: z.string().optional(),
})

const contributeSchema = z.object({
  amount: z.coerce.number().positive('Amount must be positive'),
  note: z.string().optional(),
})

type GoalFormValues = z.infer<typeof goalSchema>
type ContributeValues = z.infer<typeof contributeSchema>

function GoalForm({ initial, onSuccess }: { initial?: GoalProgressResponse; onSuccess: () => void }) {
  const qc = useQueryClient()
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<GoalFormValues>({
    resolver: zodResolver(goalSchema),
    defaultValues: initial ? { name: initial.name, description: initial.description, targetAmount: initial.targetAmount, targetDate: initial.targetDate ?? '' } : {},
  })

  async function onSubmit(values: GoalFormValues) {
    if (initial) await goalsApi.update(initial.id, values)
    else await goalsApi.create(values)
    qc.invalidateQueries({ queryKey: ['goals'] })
    onSuccess()
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Goal name</label>
        <input {...register('name')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
        {errors.name && <p className="text-rose-500 text-xs mt-1">{errors.name.message}</p>}
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Target amount</label>
        <input {...register('targetAmount')} type="number" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
        {errors.targetAmount && <p className="text-rose-500 text-xs mt-1">{errors.targetAmount.message}</p>}
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Target date (optional)</label>
        <input {...register('targetDate')} type="date" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Description (optional)</label>
        <input {...register('description')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </div>
      <div className="flex justify-end pt-2">
        <Button type="submit" loading={isSubmitting}>{initial ? 'Save' : 'Create Goal'}</Button>
      </div>
    </form>
  )
}

function ContributeForm({ goal, onSuccess }: { goal: GoalProgressResponse; onSuccess: () => void }) {
  const qc = useQueryClient()
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<ContributeValues>({ resolver: zodResolver(contributeSchema) })

  async function onSubmit(values: ContributeValues) {
    await goalsApi.contribute(goal.id, values)
    qc.invalidateQueries({ queryKey: ['goals'] })
    onSuccess()
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <p className="text-sm text-slate-600">Contributing to <strong>{goal.name}</strong></p>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Amount</label>
        <input {...register('amount')} type="number" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
        {errors.amount && <p className="text-rose-500 text-xs mt-1">{errors.amount.message}</p>}
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Note (optional)</label>
        <input {...register('note')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </div>
      <div className="flex justify-end pt-2">
        <Button type="submit" loading={isSubmitting}>Add Contribution</Button>
      </div>
    </form>
  )
}

function ProgressRing({ pct }: { pct: number }) {
  const r = 30; const c = 2 * Math.PI * r
  const offset = c - (Math.min(pct, 100) / 100) * c
  return (
    <svg width="72" height="72" className="-rotate-90">
      <circle cx="36" cy="36" r={r} fill="none" stroke="#e2e8f0" strokeWidth="5" />
      <circle cx="36" cy="36" r={r} fill="none" stroke="#3b82f6" strokeWidth="5" strokeDasharray={c} strokeDashoffset={offset} strokeLinecap="round" />
    </svg>
  )
}

export default function GoalsPage() {
  const qc = useQueryClient()
  const [showCreate, setShowCreate] = useState(false)
  const [editTarget, setEditTarget] = useState<GoalProgressResponse | null>(null)
  const [contributeTarget, setContributeTarget] = useState<GoalProgressResponse | null>(null)

  const { data: goals = [], isLoading } = useQuery({ queryKey: ['goals'], queryFn: goalsApi.list })
  const remove = useMutation({ mutationFn: goalsApi.remove, onSuccess: () => qc.invalidateQueries({ queryKey: ['goals'] }) })

  if (isLoading) return <PageSpinner />

  return (
    <div className="space-y-4">
      <div className="flex justify-end">
        <Button size="sm" onClick={() => setShowCreate(true)}>+ Add Goal</Button>
      </div>
      {goals.length === 0 ? (
        <p className="text-slate-400 text-sm text-center py-12">No goals yet. Create one to start saving!</p>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {goals.map((g) => (
            <Card key={g.id}>
              <div className="flex items-start gap-4 mb-4">
                <div className="relative flex-shrink-0">
                  <ProgressRing pct={g.progressPct} />
                  <span className="absolute inset-0 flex items-center justify-center text-sm font-bold text-slate-700">{g.progressPct}%</span>
                </div>
                <div className="flex-1 min-w-0">
                  <p className="font-semibold text-slate-800 truncate">{g.name}</p>
                  {g.targetDate && <p className="text-xs text-slate-500 mt-0.5">by {formatDate(g.targetDate)}</p>}
                  {g.onTrack !== undefined && (
                    <Badge variant={g.onTrack ? 'success' : 'warning'} className="mt-1">
                      {g.onTrack ? 'On track' : 'Behind'}
                    </Badge>
                  )}
                </div>
              </div>
              <div className="space-y-1 text-xs text-slate-500 mb-4">
                <div className="flex justify-between"><span>Saved</span><span className="font-medium text-slate-700">{formatCurrency(g.currentAmount)}</span></div>
                <div className="flex justify-between"><span>Target</span><span className="font-medium text-slate-700">{formatCurrency(g.targetAmount)}</span></div>
                {g.monthlyNeeded != null && <div className="flex justify-between"><span>Monthly needed</span><span className="font-medium text-blue-600">{formatCurrency(g.monthlyNeeded)}</span></div>}
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="primary" onClick={() => setContributeTarget(g)} className="flex-1">Contribute</Button>
                <Button size="sm" variant="secondary" onClick={() => setEditTarget(g)}>Edit</Button>
                <Button size="sm" variant="danger" onClick={() => remove.mutate(g.id)}>Del</Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Create Goal">
        <GoalForm onSuccess={() => setShowCreate(false)} />
      </Modal>
      <Modal isOpen={!!editTarget} onClose={() => setEditTarget(null)} title="Edit Goal">
        {editTarget && <GoalForm initial={editTarget} onSuccess={() => setEditTarget(null)} />}
      </Modal>
      <Modal isOpen={!!contributeTarget} onClose={() => setContributeTarget(null)} title="Add Contribution">
        {contributeTarget && <ContributeForm goal={contributeTarget} onSuccess={() => setContributeTarget(null)} />}
      </Modal>
    </div>
  )
}
