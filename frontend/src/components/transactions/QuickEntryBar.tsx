'use client'

import { useState, useRef } from 'react'
import { transactionsApi } from '@/lib/api/transactions'
import { Button } from '@/components/ui/Button'
import { formatCurrency } from '@/lib/utils/currency'
import type { AccountResponse } from '@/lib/types/account'
import type { ParseResponse } from '@/lib/types/transaction'

interface Props {
  accounts: AccountResponse[]
  onSuccess: () => void
}

export function QuickEntryBar({ accounts, onSuccess }: Props) {
  const [input, setInput] = useState('')
  const [parsed, setParsed] = useState<ParseResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null)

  function handleChange(value: string) {
    setInput(value)
    if (debounceRef.current) clearTimeout(debounceRef.current)
    if (!value.trim()) { setParsed(null); return }
    debounceRef.current = setTimeout(async () => {
      setLoading(true)
      try {
        const result = await transactionsApi.parse(value)
        setParsed(result)
      } catch {
        setParsed(null)
      } finally {
        setLoading(false)
      }
    }, 400)
  }

  async function handleSubmit() {
    if (!parsed) return
    setSubmitting(true)
    try {
      await transactionsApi.quickEntry({
        amount: parsed.amount,
        categoryId: parsed.suggestedCategoryId,
        description: parsed.description,
        accountId: accounts[0]?.id,
      })
      setInput('')
      setParsed(null)
      onSuccess()
    } catch {
      // ignore
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
      <p className="text-xs font-medium text-slate-500 mb-2">Quick Entry</p>
      <div className="flex gap-2">
        <input
          value={input}
          onChange={(e) => handleChange(e.target.value)}
          placeholder="e.g. 35k grab"
          className="flex-1 border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
          onKeyDown={(e) => e.key === 'Enter' && handleSubmit()}
        />
        <Button onClick={handleSubmit} loading={submitting} disabled={!parsed}>
          Add
        </Button>
      </div>
      {loading && <p className="text-xs text-slate-400 mt-1.5">Parsing…</p>}
      {parsed && !loading && (
        <p className="text-xs text-slate-600 mt-1.5">
          <span className="font-medium">{formatCurrency(parsed.amount)}</span>
          {parsed.description && <> · {parsed.description}</>}
          {parsed.suggestedCategoryName && (
            <> · <span className="text-blue-600">{parsed.suggestedCategoryName}</span></>
          )}
        </p>
      )}
    </div>
  )
}
