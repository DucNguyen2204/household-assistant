'use client'

import { useEffect, useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { householdApi } from '@/lib/api/household'

export default function JoinHouseholdPage() {
  const { code } = useParams<{ code: string }>()
  const router = useRouter()
  const [status, setStatus] = useState<'joining' | 'success' | 'error'>('joining')
  const [error, setError] = useState('')

  useEffect(() => {
    householdApi.join(code)
      .then(() => {
        setStatus('success')
        // Force re-login to refresh JWT with new householdId
        setTimeout(() => router.push('/login?reason=household-joined'), 1500)
      })
      .catch((err: Error) => {
        setStatus('error')
        setError(err.message ?? 'Failed to join household')
      })
  }, [code, router])

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50">
      <div className="bg-white rounded-2xl shadow-sm border border-slate-200 p-8 max-w-sm w-full text-center">
        {status === 'joining' && (
          <>
            <div className="w-12 h-12 border-4 border-blue-600 border-t-transparent rounded-full animate-spin mx-auto mb-4" />
            <p className="text-slate-600">Joining household...</p>
          </>
        )}
        {status === 'success' && (
          <>
            <div className="w-12 h-12 bg-green-100 rounded-full flex items-center justify-center mx-auto mb-4 text-2xl">✓</div>
            <p className="font-semibold text-slate-800 mb-1">Joined!</p>
            <p className="text-sm text-slate-500">Please log in again to continue.</p>
          </>
        )}
        {status === 'error' && (
          <>
            <div className="w-12 h-12 bg-red-100 rounded-full flex items-center justify-center mx-auto mb-4 text-2xl">✕</div>
            <p className="font-semibold text-slate-800 mb-1">Could not join</p>
            <p className="text-sm text-red-600 mb-4">{error}</p>
            <button
              onClick={() => router.push('/login')}
              className="text-sm text-blue-600 hover:text-blue-700"
            >
              Back to login
            </button>
          </>
        )}
      </div>
    </div>
  )
}
