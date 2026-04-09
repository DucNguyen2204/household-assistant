'use client'

import { useEffect } from 'react'
import { useRouter } from 'next/navigation'
import { getAccessToken, isTokenExpired } from '@/lib/auth/token-service'

export default function RootPage() {
  const router = useRouter()

  useEffect(() => {
    const token = getAccessToken()
    const destination = token && !isTokenExpired(token) ? '/dashboard' : '/login'
    router.replace(destination)
  }, [router])

  return null
}
