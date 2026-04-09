'use client'

import { useState, useEffect } from 'react'
import { useRouter } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useAuth } from '@/lib/context/auth-context'
import { householdApi } from '@/lib/api/household'

type Tab = 'create' | 'join'

const createSchema = z.object({
  name: z.string().min(1, 'Household name is required').max(100),
})

const joinSchema = z.object({
  code: z.string().length(8, 'Invite code must be 8 characters').toUpperCase(),
})

type CreateValues = z.infer<typeof createSchema>
type JoinValues = z.infer<typeof joinSchema>

export default function HouseholdSetupPage() {
  const router = useRouter()
  const { isAuthenticated, isLoading, user, setHouseholdId } = useAuth()
  const [tab, setTab] = useState<Tab>('create')
  const [serverError, setServerError] = useState<string | null>(null)

  useEffect(() => {
    if (!isLoading && !isAuthenticated) {
      router.replace('/login')
    }
  }, [isAuthenticated, isLoading, router])

  useEffect(() => {
    if (!isLoading && user?.householdId) {
      router.replace('/dashboard')
    }
  }, [isLoading, user, router])

  const createForm = useForm<CreateValues>({ resolver: zodResolver(createSchema) })
  const joinForm = useForm<JoinValues>({ resolver: zodResolver(joinSchema) })

  async function onCreateSubmit(values: CreateValues) {
    setServerError(null)
    try {
      const resp = await householdApi.create({ name: values.name })
      setHouseholdId(resp.id)
      router.push('/dashboard')
    } catch (err) {
      setServerError(err instanceof Error ? err.message : 'Failed to create household')
    }
  }

  async function onJoinSubmit(values: JoinValues) {
    setServerError(null)
    try {
      const resp = await householdApi.join(values.code)
      setHouseholdId(resp.id)
      router.push('/dashboard')
    } catch (err) {
      setServerError(err instanceof Error ? err.message : 'Invalid invite code')
    }
  }

  if (isLoading || !isAuthenticated) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="w-6 h-6 border-2 border-blue-600 border-t-transparent rounded-full animate-spin" />
      </div>
    )
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-900 to-slate-700 flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-white rounded-2xl shadow-xl p-8">
        <h1 className="text-2xl font-bold text-slate-900 mb-1">Set up your household</h1>
        <p className="text-slate-500 mb-6 text-sm">
          Create a new household or join an existing one with an invite code.
        </p>

        <div className="flex border-b border-slate-200 mb-6">
          {(['create', 'join'] as Tab[]).map((t) => (
            <button
              key={t}
              onClick={() => { setTab(t); setServerError(null) }}
              className={`flex-1 pb-2.5 text-sm font-medium capitalize transition-colors ${
                tab === t
                  ? 'border-b-2 border-blue-600 text-blue-600'
                  : 'text-slate-500 hover:text-slate-700'
              }`}
            >
              {t === 'create' ? 'Create household' : 'Join household'}
            </button>
          ))}
        </div>

        {tab === 'create' && (
          <form onSubmit={createForm.handleSubmit(onCreateSubmit)} className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">
                Household name
              </label>
              <input
                {...createForm.register('name')}
                type="text"
                placeholder="e.g. Smith Family"
                className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
              {createForm.formState.errors.name && (
                <p className="text-rose-500 text-xs mt-1">
                  {createForm.formState.errors.name.message}
                </p>
              )}
            </div>

            {serverError && (
              <p className="text-rose-500 text-sm bg-rose-50 px-3 py-2 rounded-lg">
                {serverError}
              </p>
            )}

            <button
              type="submit"
              disabled={createForm.formState.isSubmitting}
              className="w-full bg-blue-600 text-white rounded-lg py-2.5 text-sm font-medium hover:bg-blue-700 disabled:opacity-60 transition-colors"
            >
              {createForm.formState.isSubmitting ? 'Creating…' : 'Create household'}
            </button>
          </form>
        )}

        {tab === 'join' && (
          <form onSubmit={joinForm.handleSubmit(onJoinSubmit)} className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">
                Invite code
              </label>
              <input
                {...joinForm.register('code')}
                type="text"
                placeholder="ABCD1234"
                className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm uppercase tracking-widest focus:outline-none focus:ring-2 focus:ring-blue-500"
                maxLength={8}
              />
              {joinForm.formState.errors.code && (
                <p className="text-rose-500 text-xs mt-1">
                  {joinForm.formState.errors.code.message}
                </p>
              )}
            </div>

            {serverError && (
              <p className="text-rose-500 text-sm bg-rose-50 px-3 py-2 rounded-lg">
                {serverError}
              </p>
            )}

            <button
              type="submit"
              disabled={joinForm.formState.isSubmitting}
              className="w-full bg-blue-600 text-white rounded-lg py-2.5 text-sm font-medium hover:bg-blue-700 disabled:opacity-60 transition-colors"
            >
              {joinForm.formState.isSubmitting ? 'Joining…' : 'Join household'}
            </button>
          </form>
        )}
      </div>
    </div>
  )
}
