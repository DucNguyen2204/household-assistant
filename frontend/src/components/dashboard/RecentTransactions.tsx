import { Card } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { formatCurrency } from '@/lib/utils/currency'
import { formatDate } from '@/lib/utils/date'
import type { TransactionResponse } from '@/lib/types/transaction'

interface Props {
  transactions: TransactionResponse[]
}

export function RecentTransactions({ transactions }: Props) {
  return (
    <Card padding="none">
      <div className="px-5 py-4 border-b border-slate-100">
        <p className="text-sm font-semibold text-slate-700">Recent Transactions</p>
      </div>
      {transactions.length === 0 ? (
        <p className="text-sm text-slate-400 px-5 py-4">No transactions yet.</p>
      ) : (
        <ul className="divide-y divide-slate-50">
          {transactions.map((tx) => (
            <li key={tx.id} className="flex items-center justify-between px-5 py-3">
              <div className="min-w-0">
                <p className="text-sm font-medium text-slate-800 truncate">
                  {tx.description ?? tx.categoryName ?? '—'}
                </p>
                <p className="text-xs text-slate-400">
                  {formatDate(tx.transactionDate)} · {tx.accountName}
                </p>
              </div>
              <div className="flex items-center gap-2 flex-shrink-0 ml-4">
                <Badge variant={tx.type === 'INCOME' ? 'success' : 'neutral'}>
                  {tx.type}
                </Badge>
                <span
                  className={`text-sm font-semibold ${
                    tx.type === 'INCOME' ? 'text-emerald-600' : 'text-rose-600'
                  }`}
                >
                  {tx.type === 'INCOME' ? '+' : '-'}
                  {formatCurrency(tx.amount)}
                </span>
              </div>
            </li>
          ))}
        </ul>
      )}
    </Card>
  )
}
