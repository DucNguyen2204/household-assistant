'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { accountsApi } from '@/lib/api/accounts'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Badge } from '@/components/ui/Badge'
import { Modal } from '@/components/ui/Modal'
import { PageSpinner } from '@/components/ui/Spinner'
import { formatCurrency } from '@/lib/utils/currency'
import type { AccountResponse, CreateAccountRequest, UpdateAccountRequest } from '@/lib/types/account'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'

const schema = z.object({
  name: z.string().min(1, 'Name is required'),
  type: z.enum(['CHECKING', 'SAVINGS', 'CASH', 'CREDIT']),
  initialBalance: z.coerce.number(),
})

type FormValues = z.infer<typeof schema>

function AccountForm({ initial, onSuccess }: { initial?: AccountResponse; onSuccess: () => void }) {
  const qc = useQueryClient()
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: initial ? { name: initial.name, type: initial.type, initialBalance: initial.initialBalance } : { type: 'CHECKING', initialBalance: 0 },
  })

  async function onSubmit(values: FormValues) {
    if (initial) await accountsApi.update(initial.id, values as UpdateAccountRequest)
    else await accountsApi.create(values as CreateAccountRequest)
    qc.invalidateQueries({ queryKey: ['accounts'] })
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
          <option value="CHECKING">Checking</option>
          <option value="SAVINGS">Savings</option>
          <option value="CASH">Cash</option>
          <option value="CREDIT">Credit</option>
        </select>
      </div>
      <div>
        <label className="block text-sm font-medium text-slate-700 mb-1">Initial Balance</label>
        <input {...register('initialBalance')} type="number" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </div>
      <div className="flex justify-end pt-2">
        <Button type="submit" loading={isSubmitting}>{initial ? 'Save' : 'Create Account'}</Button>
      </div>
    </form>
  )
}

const TYPE_VARIANT: Record<string, 'info' | 'success' | 'neutral' | 'warning'> = {
  CHECKING: 'info', SAVINGS: 'success', CASH: 'neutral', CREDIT: 'warning',
}

export default function AccountsPage() {
  const qc = useQueryClient()
  const [showCreate, setShowCreate] = useState(false)
  const [editTarget, setEditTarget] = useState<AccountResponse | null>(null)
  const { data: accounts = [], isLoading } = useQuery({ queryKey: ['accounts'], queryFn: accountsApi.list })
  const remove = useMutation({ mutationFn: accountsApi.remove, onSuccess: () => qc.invalidateQueries({ queryKey: ['accounts'] }) })

  if (isLoading) return <PageSpinner />

  return (
    <div className="space-y-4">
      <div className="flex justify-between items-center">
        <p className="text-sm text-slate-500">{accounts.length} account{accounts.length !== 1 ? 's' : ''}</p>
        <Button size="sm" onClick={() => setShowCreate(true)}>+ Add Account</Button>
      </div>
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {accounts.map((a) => (
          <Card key={a.id}>
            <div className="flex items-start justify-between mb-3">
              <div>
                <p className="font-semibold text-slate-800">{a.name}</p>
                <Badge variant={TYPE_VARIANT[a.type] ?? 'neutral'} className="mt-1">{a.type}</Badge>
              </div>
              <div className="flex gap-2">
                <button onClick={() => setEditTarget(a)} className="text-blue-500 text-xs hover:underline">Edit</button>
                <button onClick={() => remove.mutate(a.id)} className="text-rose-500 text-xs hover:underline">Delete</button>
              </div>
            </div>
            <p className="text-xs text-slate-500">Initial balance</p>
            <p className="text-lg font-bold text-slate-800">{formatCurrency(a.initialBalance)}</p>
          </Card>
        ))}
      </div>
      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Add Account">
        <AccountForm onSuccess={() => setShowCreate(false)} />
      </Modal>
      <Modal isOpen={!!editTarget} onClose={() => setEditTarget(null)} title="Edit Account">
        {editTarget && <AccountForm initial={editTarget} onSuccess={() => setEditTarget(null)} />}
      </Modal>
    </div>
  )
}
