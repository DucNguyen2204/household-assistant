'use client'

import { useState } from 'react'
import Link from 'next/link'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { shoppingApi } from '@/lib/api/shopping'

export default function ShoppingPage() {
  const queryClient = useQueryClient()
  const [newName, setNewName] = useState('')
  const [creating, setCreating] = useState(false)

  const { data: lists = [], isLoading } = useQuery({
    queryKey: ['shopping-lists'],
    queryFn: shoppingApi.listAll,
  })

  const createMutation = useMutation({
    mutationFn: (name: string) => shoppingApi.createList(name),
    onSuccess: () => { queryClient.invalidateQueries({ queryKey: ['shopping-lists'] }); setNewName(''); setCreating(false) },
  })

  const deleteMutation = useMutation({
    mutationFn: shoppingApi.deleteList,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['shopping-lists'] }),
  })

  function submit(e: React.FormEvent) {
    e.preventDefault()
    if (!newName.trim()) return
    createMutation.mutate(newName.trim())
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-slate-900">Shopping Lists</h1>
        <button
          onClick={() => setCreating(true)}
          className="text-sm bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700 transition-colors"
        >
          + New List
        </button>
      </div>

      {creating && (
        <form onSubmit={submit} className="flex gap-2">
          <input
            autoFocus
            type="text"
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            placeholder="List name"
            className="flex-1 text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
          />
          <button type="submit" className="text-sm bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700">Save</button>
          <button type="button" onClick={() => setCreating(false)} className="text-sm text-slate-500 hover:text-slate-700 px-3 py-2">Cancel</button>
        </form>
      )}

      {isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 3 }).map((_, i) => (
            <div key={i} className="h-16 bg-slate-200 rounded-lg animate-pulse" />
          ))}
        </div>
      ) : lists.length === 0 ? (
        <div className="text-center py-12 text-slate-400">No shopping lists yet</div>
      ) : (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {lists.map((list) => {
            const checked = list.items?.filter((i) => i.checked).length ?? 0
            const total = list.items?.length ?? 0
            return (
              <div key={list.id} className="p-4 bg-white rounded-xl border border-slate-200 hover:border-blue-300 transition-colors">
                <div className="flex items-start justify-between mb-2">
                  <Link href={`/shopping/lists/${list.id}`} className="font-semibold text-slate-800 hover:text-blue-600">
                    {list.name}
                  </Link>
                  <button
                    onClick={() => deleteMutation.mutate(list.id)}
                    className="text-xs text-slate-400 hover:text-red-500"
                  >
                    ✕
                  </button>
                </div>
                <p className="text-xs text-slate-500">{checked}/{total} items checked</p>
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
