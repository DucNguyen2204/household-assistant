'use client'

import { useReducer, useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { transactionsApi } from '@/lib/api/transactions'
import { categoriesApi } from '@/lib/api/categories'
import { accountsApi } from '@/lib/api/accounts'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Badge } from '@/components/ui/Badge'
import { Modal } from '@/components/ui/Modal'
import { formatCurrency } from '@/lib/utils/currency'
import { formatDate } from '@/lib/utils/date'
import type { TransactionFilters, TransactionResponse } from '@/lib/types/transaction'
import { TransactionForm } from '@/components/transactions/TransactionForm'
import { QuickEntryBar } from '@/components/transactions/QuickEntryBar'

function filtersReducer(
  state: TransactionFilters,
  patch: Partial<TransactionFilters>
): TransactionFilters {
  return { ...state, ...patch, page: patch.page ?? 0 }
}

export default function TransactionsPage() {
  const qc = useQueryClient()
  const [filters, dispatch] = useReducer(filtersReducer, { page: 0, size: 20 })
  const [editTarget, setEditTarget] = useState<TransactionResponse | null>(null)
  const [showCreate, setShowCreate] = useState(false)

  const { data, isLoading } = useQuery({
    queryKey: ['transactions', filters],
    queryFn: () => transactionsApi.list(filters),
    placeholderData: (prev) => prev,
  })

  const { data: categories = [] } = useQuery({
    queryKey: ['categories'],
    queryFn: categoriesApi.list,
  })

  const { data: accounts = [] } = useQuery({
    queryKey: ['accounts'],
    queryFn: accountsApi.list,
  })

  const remove = useMutation({
    mutationFn: transactionsApi.remove,
    onSuccess: () => qc.invalidateQueries({ queryKey: ['transactions'] }),
  })

  const txs = data?.content ?? []
  const totalPages = data?.totalPages ?? 1
  const currentPage = data?.number ?? 0

  return (
    <div className="space-y-4">
      <QuickEntryBar accounts={accounts} onSuccess={() => qc.invalidateQueries({ queryKey: ['transactions'] })} />

      {/* Filters */}
      <Card padding="sm">
        <div className="flex flex-wrap gap-3 items-center">
          <select
            className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm"
            onChange={(e) => dispatch({ category: e.target.value || undefined })}
          >
            <option value="">All categories</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
          <select
            className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm"
            onChange={(e) => dispatch({ type: (e.target.value || undefined) as TransactionFilters['type'] })}
          >
            <option value="">All types</option>
            <option value="INCOME">Income</option>
            <option value="EXPENSE">Expense</option>
            <option value="TRANSFER">Transfer</option>
          </select>
          <input
            type="date"
            className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm"
            onChange={(e) => dispatch({ from: e.target.value || undefined })}
          />
          <input
            type="date"
            className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm"
            onChange={(e) => dispatch({ to: e.target.value || undefined })}
          />
          <input
            placeholder="Search…"
            className="border border-slate-200 rounded-lg px-2 py-1.5 text-sm"
            onChange={(e) => dispatch({ search: e.target.value || undefined })}
          />
          <Button size="sm" onClick={() => setShowCreate(true)} className="ml-auto">
            + Add
          </Button>
        </div>
      </Card>

      {/* Table */}
      <Card padding="none">
        {isLoading ? (
          <div className="p-8 text-center text-slate-400 text-sm">Loading…</div>
        ) : txs.length === 0 ? (
          <div className="p-8 text-center text-slate-400 text-sm">No transactions found.</div>
        ) : (
          <table className="w-full text-sm">
            <thead className="bg-slate-50 border-b border-slate-100">
              <tr>
                {['Date', 'Description', 'Category', 'Account', 'Type', 'Amount', ''].map((h) => (
                  <th key={h} className="text-left px-4 py-3 text-xs font-medium text-slate-500">
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-50">
              {txs.map((tx) => (
                <tr key={tx.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 text-slate-500">{formatDate(tx.transactionDate)}</td>
                  <td className="px-4 py-3 font-medium text-slate-800 max-w-[180px] truncate">
                    {tx.description ?? '—'}
                  </td>
                  <td className="px-4 py-3 text-slate-500">{tx.categoryName ?? '—'}</td>
                  <td className="px-4 py-3 text-slate-500">{tx.accountName}</td>
                  <td className="px-4 py-3">
                    <Badge variant={tx.type === 'INCOME' ? 'success' : 'neutral'}>
                      {tx.type}
                    </Badge>
                  </td>
                  <td className={`px-4 py-3 font-semibold ${tx.type === 'INCOME' ? 'text-emerald-600' : 'text-rose-600'}`}>
                    {tx.type === 'INCOME' ? '+' : '-'}{formatCurrency(tx.amount)}
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex gap-2">
                      <button onClick={() => setEditTarget(tx)} className="text-blue-500 hover:underline text-xs">Edit</button>
                      <button onClick={() => remove.mutate(tx.id)} className="text-rose-500 hover:underline text-xs">Del</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {/* Pagination */}
        <div className="flex items-center justify-between px-4 py-3 border-t border-slate-100">
          <span className="text-xs text-slate-400">
            Page {currentPage + 1} of {totalPages} · {data?.totalElements ?? 0} total
          </span>
          <div className="flex gap-2">
            <Button size="sm" variant="secondary" disabled={currentPage === 0}
              onClick={() => dispatch({ page: currentPage - 1 })}>‹ Prev</Button>
            <Button size="sm" variant="secondary" disabled={currentPage >= totalPages - 1}
              onClick={() => dispatch({ page: currentPage + 1 })}>Next ›</Button>
          </div>
        </div>
      </Card>

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Add Transaction">
        <TransactionForm
          accounts={accounts}
          categories={categories}
          onSuccess={() => { setShowCreate(false); qc.invalidateQueries({ queryKey: ['transactions'] }) }}
        />
      </Modal>
      <Modal isOpen={!!editTarget} onClose={() => setEditTarget(null)} title="Edit Transaction">
        {editTarget && (
          <TransactionForm
            accounts={accounts}
            categories={categories}
            initial={editTarget}
            onSuccess={() => { setEditTarget(null); qc.invalidateQueries({ queryKey: ['transactions'] }) }}
          />
        )}
      </Modal>
    </div>
  )
}
