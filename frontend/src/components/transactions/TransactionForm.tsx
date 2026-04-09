'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { transactionsApi } from '@/lib/api/transactions'
import { Button } from '@/components/ui/Button'
import { toIsoDate } from '@/lib/utils/date'
import type { AccountResponse } from '@/lib/types/account'
import type { CategoryResponse } from '@/lib/types/category'
import type { TransactionResponse } from '@/lib/types/transaction'

const schema = z.object({
  accountId: z.string().min(1, 'Account is required'),
  categoryId: z.string().optional(),
  amount: z.coerce.number().positive('Amount must be positive'),
  type: z.enum(['INCOME', 'EXPENSE', 'TRANSFER']),
  description: z.string().optional(),
  transactionDate: z.string().min(1, 'Date is required'),
  notes: z.string().optional(),
})

type FormValues = z.infer<typeof schema>

interface Props {
  accounts: AccountResponse[]
  categories: CategoryResponse[]
  initial?: TransactionResponse
  onSuccess: () => void
}

export function TransactionForm({ accounts, categories, initial, onSuccess }: Props) {
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: initial
      ? {
          accountId: initial.accountId,
          categoryId: initial.categoryId ?? '',
          amount: initial.amount,
          type: initial.type,
          description: initial.description ?? '',
          transactionDate: initial.transactionDate,
          notes: initial.notes ?? '',
        }
      : { type: 'EXPENSE', transactionDate: toIsoDate(new Date()) },
  })

  async function onSubmit(values: FormValues) {
    if (initial) {
      await transactionsApi.update(initial.id, values)
    } else {
      await transactionsApi.create({ ...values, accountId: values.accountId })
    }
    onSuccess()
  }

  const Field = ({ label, children, error }: { label: string; children: React.ReactNode; error?: string }) => (
    <div>
      <label className="block text-sm font-medium text-slate-700 mb-1">{label}</label>
      {children}
      {error && <p className="text-rose-500 text-xs mt-1">{error}</p>}
    </div>
  )

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <div className="grid grid-cols-2 gap-4">
        <Field label="Amount" error={errors.amount?.message}>
          <input {...register('amount')} type="number" placeholder="0" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
        </Field>
        <Field label="Type" error={errors.type?.message}>
          <select {...register('type')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
            <option value="EXPENSE">Expense</option>
            <option value="INCOME">Income</option>
            <option value="TRANSFER">Transfer</option>
          </select>
        </Field>
      </div>
      <Field label="Account" error={errors.accountId?.message}>
        <select {...register('accountId')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
          <option value="">Select account</option>
          {accounts.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
        </select>
      </Field>
      <Field label="Category">
        <select {...register('categoryId')} className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
          <option value="">No category</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </Field>
      <Field label="Date" error={errors.transactionDate?.message}>
        <input {...register('transactionDate')} type="date" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </Field>
      <Field label="Description">
        <input {...register('description')} placeholder="Optional" className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </Field>
      <div className="flex justify-end gap-2 pt-2">
        <Button type="submit" loading={isSubmitting}>
          {initial ? 'Save Changes' : 'Add Transaction'}
        </Button>
      </div>
    </form>
  )
}
