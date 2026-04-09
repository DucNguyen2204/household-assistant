'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { categoriesApi } from '@/lib/api/categories'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Badge } from '@/components/ui/Badge'
import { Modal } from '@/components/ui/Modal'
import { PageSpinner } from '@/components/ui/Spinner'
import type { CategoryResponse } from '@/lib/types/category'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'

const schema = z.object({
  name: z.string().min(1, 'Name is required'),
  type: z.enum(['INCOME', 'EXPENSE']),
  icon: z.string().optional(),
})
type FormValues = z.infer<typeof schema>

function CategoryForm({ initial, onSuccess }: { initial?: CategoryResponse; onSuccess: () => void }) {
  const qc = useQueryClient()
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: initial ? { name: initial.name, type: initial.type, icon: initial.icon ?? '' } : { type: 'EXPENSE' },
  })

  async function onSubmit(values: FormValues) {
    if (initial) await categoriesApi.update(initial.id, values)
    else await categoriesApi.create(values)
    qc.invalidateQueries({ queryKey: ['categories'] })
    onSuccess()
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Name</label>
        <input {...register('name')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
        {errors.name && <p className="text-rose-500 text-xs mt-1">{errors.name.message}</p>}
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Type</label>
        <select {...register('type')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
          <option value="EXPENSE">Expense</option>
          <option value="INCOME">Income</option>
        </select>
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Icon (emoji)</label>
        <input {...register('icon')} placeholder="e.g. 🍔" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </div>
      <div className="flex justify-end pt-2">
        <Button type="submit" loading={isSubmitting}>{initial ? 'Save' : 'Create'}</Button>
      </div>
    </form>
  )
}

export default function CategoriesPage() {
  const qc = useQueryClient()
  const [showCreate, setShowCreate] = useState(false)
  const [editTarget, setEditTarget] = useState<CategoryResponse | null>(null)
  const { data: categories = [], isLoading } = useQuery({ queryKey: ['categories'], queryFn: categoriesApi.list })
  const remove = useMutation({ mutationFn: categoriesApi.remove, onSuccess: () => qc.invalidateQueries({ queryKey: ['categories'] }) })

  if (isLoading) return <PageSpinner />

  const income = categories.filter((c) => c.type === 'INCOME')
  const expense = categories.filter((c) => c.type === 'EXPENSE')

  const CategoryRow = ({ c }: { c: CategoryResponse }) => (
    <div className="flex items-center justify-between py-2.5 border-b border-slate-50 last:border-0">
      <div className="flex items-center gap-2">
        <span className="text-lg">{c.icon ?? '•'}</span>
        <span className="text-sm font-medium text-slate-800">{c.name}</span>
        {c.isSystem && <Badge variant="neutral" className="text-xs">system</Badge>}
      </div>
      {!c.isSystem && (
        <div className="flex gap-2">
          <button onClick={() => setEditTarget(c)} className="text-blue-500 text-xs hover:underline">Edit</button>
          <button onClick={() => remove.mutate(c.id)} className="text-rose-500 text-xs hover:underline">Del</button>
        </div>
      )}
    </div>
  )

  return (
    <div className="space-y-4">
      <div className="flex justify-end">
        <Button size="sm" onClick={() => setShowCreate(true)}>+ Add Category</Button>
      </div>
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Card>
          <p className="text-sm font-semibold text-slate-700 mb-3 flex items-center gap-2">
            <Badge variant="success">INCOME</Badge> Income categories
          </p>
          {income.map((c) => <CategoryRow key={c.id} c={c} />)}
        </Card>
        <Card>
          <p className="text-sm font-semibold text-slate-700 mb-3 flex items-center gap-2">
            <Badge variant="alert">EXPENSE</Badge> Expense categories
          </p>
          {expense.map((c) => <CategoryRow key={c.id} c={c} />)}
        </Card>
      </div>
      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Add Category">
        <CategoryForm onSuccess={() => setShowCreate(false)} />
      </Modal>
      <Modal isOpen={!!editTarget} onClose={() => setEditTarget(null)} title="Edit Category">
        {editTarget && <CategoryForm initial={editTarget} onSuccess={() => setEditTarget(null)} />}
      </Modal>
    </div>
  )
}
