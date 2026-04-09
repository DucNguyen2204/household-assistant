'use client'

import { useEffect, useRef, useState } from 'react'
import { connectNotificationStream } from '@/lib/api/notifications'
import type { NotificationResponse } from '@/lib/types/notification'

/**
 * Maintains a persistent SSE connection to the notification stream.
 * New notifications are prepended to the list and unread count is tracked.
 */
export function useNotificationStream() {
  const [notifications, setNotifications] = useState<NotificationResponse[]>([])
  const [unreadCount, setUnreadCount] = useState(0)
  const cleanupRef = useRef<(() => void) | null>(null)

  useEffect(() => {
    cleanupRef.current = connectNotificationStream((n) => {
      setNotifications((prev) => [n, ...prev])
      if (!n.read) setUnreadCount((c) => c + 1)
    })

    return () => {
      cleanupRef.current?.()
    }
  }, [])

  const clearUnread = () => setUnreadCount(0)

  return { notifications, unreadCount, clearUnread }
}
