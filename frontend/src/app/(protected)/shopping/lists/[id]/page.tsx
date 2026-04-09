'use client'

import { useState } from 'react'
import { useParams } from 'next/navigation'
import Link from 'next/link'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { shoppingApi } from '@/lib/api/shopping'
import { cn } from '@/lib/utils/cn'

export default function ShoppingListPage() {
  const { id } = useParams<{ id: string }>()
  const queryClient = useQueryClient()
  const [newItem, setNewItem] = useState('')
  const [quantity, setQuantity] = useState('')

  const { data: list, isLoading } = useQuery({
    queryKey: ['shopping-list', id],
    queryFn: () => shoppingApi.getList(id),
  })

  const addMutation = useMutation({
    mutationFn: () => shoppingApi.addItem(id, newItem.trim(), quantity || undefined),
    onSuccess: () => { queryClient.invalidateQueries({ queryKey: ['shopping-list', id] }); setNewItem(''); setQuantity('') },
  })

  const checkMutation = useMutation({
    mutationFn: ({ itemId, checked }: { itemId: string; checked: boolean }) =>
      shoppingApi.checkItem(id, itemId, checked),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['shopping-list', id] }),
  })

  const deleteMutation = useMutation({
    mutationFn: (itemId: string) => shoppingApi.deleteItem(id, itemId),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['shopping-list', id] }),
  })

  function submitItem(e: React.FormEvent) {
    e.preventDefault()
    if (!newItem.trim()) return
    addMutation.mutate()
  }

  if (isLoading) return <div className="animate-pulse space-y-3">{Array.from({ length: 5 }).map((_, i) => <div key={i} className="h-12 bg-slate-200 rounded-lg" />)}</div>
  if (!list) return <div className="text-center py-12 text-slate-400">List not found</div>

  const unchecked = list.items.filter((i) => !i.checked)
  const checked = list.items.filter((i) => i.checked)

  return (
    <div className="space-y-6 max-w-lg">
      <div className="flex items-center gap-2">
        <Link href="/shopping" className="text-slate-400 hover:text-slate-600 text-sm">← Back</Link>
        <h1 className="text-2xl font-bold text-slate-900">{list.name}</h1>
      </div>

      <form onSubmit={submitItem} className="flex gap-2">
        <input
          type="text"
          value={newItem}
          onChange={(e) => setNewItem(e.target.value)}
          placeholder="Add item..."
          className="flex-1 text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
        />
        <input
          type="text"
          value={quantity}
          onChange={(e) => setQuantity(e.target.value)}
          placeholder="Qty"
          className="w-20 text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
        />
        <button type="submit" className="text-sm bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700">Add</button>
      </form>

      <div className="space-y-1">
        {unchecked.map((item) => (
          <div key={item.id} className="flex items-center gap-3 p-3 bg-white rounded-lg border border-slate-200">
            <button
              onClick={() => checkMutation.mutate({ itemId: item.id, checked: true })}
              className="w-5 h-5 rounded border-2 border-slate-300 hover:border-blue-400 flex-shrink-0"
            />
            <span className="flex-1 text-sm">{item.name}</span>
            {item.quantity && <span className="text-xs text-slate-400">{item.quantity} {item.unit}</span>}
            <button onClick={() => deleteMutation.mutate(item.id)} className="text-xs text-slate-300 hover:text-red-400">✕</button>
          </div>
        ))}

        {checked.length > 0 && (
          <>
            <p className="text-xs text-slate-400 uppercase tracking-wide pt-3 pb-1">Checked ({checked.length})</p>
            {checked.map((item) => (
              <div key={item.id} className="flex items-center gap-3 p-3 bg-slate-50 rounded-lg border border-slate-100 opacity-60">
                <button
                  onClick={() => checkMutation.mutate({ itemId: item.id, checked: false })}
                  className="w-5 h-5 rounded border-2 border-green-400 bg-green-400 flex items-center justify-center flex-shrink-0"
                >
                  <span className="text-white text-xs">✓</span>
                </button>
                <span className={cn('flex-1 text-sm line-through text-slate-400')}>{item.name}</span>
                <button onClick={() => deleteMutation.mutate(item.id)} className="text-xs text-slate-300 hover:text-red-400">✕</button>
              </div>
            ))}
          </>
        )}

        {list.items.length === 0 && (
          <div className="text-center py-8 text-slate-400">Nothing on this list yet</div>
        )}
      </div>
    </div>
  )
}
