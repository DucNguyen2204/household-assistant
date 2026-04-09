'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { budgetsApi } from '@/lib/api/budgets'
import { categoriesApi } from '@/lib/api/categories'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Modal } from '@/components/ui/Modal'
import { PageSpinner } from '@/components/ui/Spinner'
import { formatCurrency } from '@/lib/utils/currency'
import { cn } from '@/lib/utils/cn'
import type { BudgetResponse } from '@/lib/types/budget'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'

const schema = z.object({
  categoryId: z.string().min(1, 'Category is required'),
  monthlyLimit: z.coerce.number().positive('Limit must be positive'),
  alertThresholdPct: z.coerce.number().min(10).max(100),
  type: z.enum(['ENVELOPE', 'CAP']),
})
type FormValues = z.infer<typeof schema>

function BudgetForm({ initial, onSuccess }: { initial?: BudgetResponse; onSuccess: () => void }) {
  const qc = useQueryClient()
  const { data: categories = [] } = useQuery({ queryKey: ['categories'], queryFn: categoriesApi.list })
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: initial ? { categoryId: initial.categoryId, monthlyLimit: initial.monthlyLimit, alertThresholdPct: initial.alertThresholdPct, type: initial.type } : { type: 'CAP', alertThresholdPct: 80 },
  })

  async function onSubmit(values: FormValues) {
    if (initial) await budgetsApi.update(initial.id, values)
    else await budgetsApi.create(values)
    qc.invalidateQueries({ queryKey: ['budgets'] })
    onSuccess()
  }

  const expenseCategories = categories.filter((c) => c.type === 'EXPENSE')

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Category</label>
        <select {...register('categoryId')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
          <option value="">Select category</option>
          {expenseCategories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        {errors.categoryId && <p className="text-rose-500 text-xs mt-1">{errors.categoryId.message}</p>}
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Monthly Limit (VND)</label>
        <input {...register('monthlyLimit')} type="number" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
        {errors.monthlyLimit && <p className="text-rose-500 text-xs mt-1">{errors.monthlyLimit.message}</p>}
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Alert threshold (%)</label>
        <input {...register('alertThresholdPct')} type="number" min={10} max={100} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Type</label>
        <select {...register('type')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
          <option value="CAP">Cap</option>
          <option value="ENVELOPE">Envelope</option>
        </select>
      </div>
      <div className="flex justify-end pt-2">
        <Button type="submit" loading={isSubmitting}>{initial ? 'Save' : 'Create Budget'}</Button>
      </div>
    </form>
  )
}

export default function BudgetsPage() {
  const qc = useQueryClient()
  const [showCreate, setShowCreate] = useState(false)
  const [editTarget, setEditTarget] = useState<BudgetResponse | null>(null)
  const [view, setView] = useState<'list' | 'status'>('status')

  const { data: budgets = [], isLoading: loadingBudgets } = useQuery({ queryKey: ['budgets'], queryFn: budgetsApi.list })
  const { data: statuses = [], isLoading: loadingStatus } = useQuery({ queryKey: ['budgets', 'status'], queryFn: budgetsApi.status })
  const remove = useMutation({ mutationFn: budgetsApi.remove, onSuccess: () => qc.invalidateQueries({ queryKey: ['budgets'] }) })

  if (loadingBudgets || loadingStatus) return <PageSpinner />

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2 justify-between">
        <div className="flex border border-slate-200 rounded-lg overflow-hidden">
          <button onClick={() => setView('status')} className={cn('px-3 py-1.5 text-sm', view === 'status' ? 'bg-blue-600 text-white' : 'text-slate-600 hover:bg-slate-50')}>Status</button>
          <button onClick={() => setView('list')} className={cn('px-3 py-1.5 text-sm', view === 'list' ? 'bg-blue-600 text-white' : 'text-slate-600 hover:bg-slate-50')}>Manage</button>
        </div>
        <Button size="sm" onClick={() => setShowCreate(true)}>+ Add Budget</Button>
      </div>

      {view === 'status' ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {statuses.map((s) => {
            const pct = Math.min(s.spentPercent, 100)
            const barColor = s.alertFired ? 'bg-rose-500' : pct >= 80 ? 'bg-amber-400' : 'bg-emerald-500'
            return (
              <Card key={s.budgetId}>
                <div className="flex justify-between mb-2">
                  <p className="font-medium text-slate-800">{s.categoryName}</p>
                  <span className={cn('text-sm font-semibold', s.alertFired ? 'text-rose-600' : 'text-slate-600')}>{pct.toFixed(0)}%</span>
                </div>
                <div className="h-2 bg-slate-100 rounded-full mb-2">
                  <div className={cn('h-full rounded-full', barColor)} style={{ width: `${pct}%` }} />
                </div>
                <div className="flex justify-between text-xs text-slate-500">
                  <span>{formatCurrency(s.spentAmount)} spent</span>
                  <span>{formatCurrency(s.monthlyLimit)} limit</span>
                </div>
              </Card>
            )
          })}
          {statuses.length === 0 && <p className="text-slate-400 text-sm">No budgets set up.</p>}
        </div>
      ) : (
        <Card padding="none">
          <table className="w-full text-sm">
            <thead className="bg-slate-50 border-b border-slate-100">
              <tr>
                {['Category', 'Monthly Limit', 'Alert %', 'Type', ''].map((h) => (
                  <th key={h} className="text-left px-4 py-3 text-xs font-medium text-slate-500">{h}</th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-50">
              {budgets.map((b) => (
                <tr key={b.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-medium">{b.categoryName}</td>
                  <td className="px-4 py-3">{formatCurrency(b.monthlyLimit)}</td>
                  <td className="px-4 py-3">{b.alertThresholdPct}%</td>
                  <td className="px-4 py-3 text-slate-500">{b.type}</td>
                  <td className="px-4 py-3">
                    <div className="flex gap-2">
                      <button onClick={() => setEditTarget(b)} className="text-blue-500 text-xs hover:underline">Edit</button>
                      <button onClick={() => remove.mutate(b.id)} className="text-rose-500 text-xs hover:underline">Del</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Add Budget">
        <BudgetForm onSuccess={() => setShowCreate(false)} />
      </Modal>
      <Modal isOpen={!!editTarget} onClose={() => setEditTarget(null)} title="Edit Budget">
        {editTarget && <BudgetForm initial={editTarget} onSuccess={() => setEditTarget(null)} />}
      </Modal>
    </div>
  )
}
