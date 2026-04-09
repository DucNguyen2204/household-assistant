'use client'

import { useState, useEffect } from 'react'
import { notificationsApi } from '@/lib/api/notifications'

function urlBase64ToUint8Array(base64String: string): Uint8Array {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4)
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/')
  const raw = window.atob(base64)
  const output = new Uint8Array(raw.length)
  for (let i = 0; i < raw.length; i++) output[i] = raw.charCodeAt(i)
  return output
}

export default function NotificationSettingsPage() {
  const [supported, setSupported] = useState(false)
  const [subscribed, setSubscribed] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setSupported('serviceWorker' in navigator && 'PushManager' in window)
    navigator.serviceWorker?.ready.then(async (reg) => {
      const sub = await reg.pushManager.getSubscription()
      setSubscribed(!!sub)
    }).catch(() => {})
  }, [])

  async function subscribe() {
    setLoading(true)
    setError(null)
    try {
      const vapidKey = await notificationsApi.getVapidPublicKey()
      if (!vapidKey) throw new Error('VAPID key not configured on server')

      const reg = await navigator.serviceWorker.register('/sw.js')
      const sub = await reg.pushManager.subscribe({
        userVisibleOnly: true,
        applicationServerKey: urlBase64ToUint8Array(vapidKey) as unknown as ArrayBuffer,
      })
      const json = sub.toJSON()
      const keys = json.keys as { p256dh: string; auth: string }
      await notificationsApi.subscribe({ endpoint: sub.endpoint, p256dh: keys.p256dh, auth: keys.auth })
      setSubscribed(true)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to enable push notifications')
    } finally {
      setLoading(false)
    }
  }

  async function unsubscribe() {
    setLoading(true)
    setError(null)
    try {
      const reg = await navigator.serviceWorker.ready
      const sub = await reg.pushManager.getSubscription()
      if (sub) {
        const json = sub.toJSON()
        const keys = json.keys as { p256dh: string; auth: string }
        await notificationsApi.unsubscribe({ endpoint: sub.endpoint, p256dh: keys.p256dh, auth: keys.auth })
        await sub.unsubscribe()
      }
      setSubscribed(false)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to disable push notifications')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="space-y-6 max-w-lg">
      <h1 className="text-2xl font-bold text-slate-900">Push Notifications</h1>

      <div className="p-5 bg-white rounded-xl border border-slate-200">
        <h2 className="font-semibold text-slate-800 mb-1">Browser Push Notifications</h2>
        <p className="text-sm text-slate-500 mb-4">
          Receive alerts for overdue chores, bill reminders, and upcoming calendar events even when the app is not open.
        </p>

        {!supported && (
          <p className="text-sm text-amber-600 bg-amber-50 border border-amber-200 rounded-lg px-4 py-3">
            Your browser does not support push notifications.
          </p>
        )}

        {supported && (
          <div className="flex items-center gap-3">
            <div className={`w-10 h-6 rounded-full transition-colors ${subscribed ? 'bg-blue-600' : 'bg-slate-200'}`}>
              <div className={`w-5 h-5 bg-white rounded-full shadow transform transition-transform mt-0.5 ${subscribed ? 'translate-x-4 ml-0.5' : 'translate-x-0.5'}`} />
            </div>
            <button
              disabled={loading}
              onClick={subscribed ? unsubscribe : subscribe}
              className="text-sm text-blue-600 hover:text-blue-700 disabled:opacity-50"
            >
              {loading ? 'Working...' : subscribed ? 'Disable push notifications' : 'Enable push notifications'}
            </button>
          </div>
        )}

        {error && (
          <p className="mt-3 text-sm text-red-600 bg-red-50 border border-red-200 rounded-lg px-4 py-3">{error}</p>
        )}
      </div>
    </div>
  )
}
