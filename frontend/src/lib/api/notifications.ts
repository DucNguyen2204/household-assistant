import { apiClient } from './client'
import { getAccessToken } from '@/lib/auth/token-service'
import type { NotificationResponse, PagedNotifications } from '@/lib/types/notification'

const BASE = process.env.NEXT_PUBLIC_API_URL ?? '/api/v1'

export const notificationsApi = {
  list: (page = 0, size = 20) =>
    apiClient.get<PagedNotifications>('/notifications', { params: { page, size } }).then((r) => r.data),

  markRead: (id: string) =>
    apiClient.patch<NotificationResponse>(`/notifications/${id}/read`).then((r) => r.data),

  markAllRead: () =>
    apiClient.patch('/notifications/read-all'),

  getVapidPublicKey: () =>
    apiClient.get<string>('/notifications/push/vapid-public-key').then((r) => r.data),

  subscribe: (subscription: { endpoint: string; p256dh: string; auth: string }) =>
    apiClient.post('/notifications/push/subscribe', subscription),

  unsubscribe: (subscription: { endpoint: string; p256dh: string; auth: string }) =>
    apiClient.delete('/notifications/push/subscribe', { data: subscription }),
}

/**
 * Opens a persistent SSE connection to the notification stream.
 * Uses native fetch (not Axios) to support streaming.
 * Returns a cleanup function to close the connection.
 */
export function connectNotificationStream(
  onNotification: (n: NotificationResponse) => void,
  onError?: (err: string) => void
): () => void {
  const token = getAccessToken()
  let active = true
  let reader: ReadableStreamDefaultReader<Uint8Array> | null = null

  async function connect() {
    try {
      const response = await fetch(`${BASE}/notifications/stream`, {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      })
      if (!response.ok || !response.body) {
        onError?.(`SSE connect failed: ${response.status}`)
        return
      }

      reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      while (active) {
        const { done, value } = await reader.read()
        if (done || !active) break

        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() ?? ''

        for (const line of lines) {
          if (!line.startsWith('data:')) continue
          const payload = line.slice(5).trim()
          if (!payload) continue
          try {
            onNotification(JSON.parse(payload) as NotificationResponse)
          } catch {
            // ignore malformed events
          }
        }
      }
    } catch (err) {
      if (active) onError?.('SSE stream error')
    }
  }

  connect()

  return () => {
    active = false
    reader?.cancel().catch(() => {})
  }
}
