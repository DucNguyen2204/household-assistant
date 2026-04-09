// Service Worker — handles VAPID Web Push notifications
self.addEventListener('push', (event) => {
  if (!event.data) return

  let payload = { title: 'HomeAI', body: 'You have a new notification' }
  try {
    payload = event.data.json()
  } catch {
    payload.body = event.data.text()
  }

  event.waitUntil(
    self.registration.showNotification(payload.title, {
      body: payload.body,
      icon: '/icon-192.png',
      badge: '/icon-192.png',
    })
  )
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  event.waitUntil(
    clients.matchAll({ type: 'window' }).then((windowClients) => {
      if (windowClients.length > 0) {
        windowClients[0].focus()
      } else {
        clients.openWindow('/')
      }
    })
  )
})
