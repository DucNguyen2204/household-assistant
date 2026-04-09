import { getAccessToken } from '@/lib/auth/token-service'

const BASE = process.env.NEXT_PUBLIC_API_URL ?? '/api/v1'

export interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}

export interface ConversationSummary {
  id: string
  createdAt: string
  updatedAt: string
  preview: string
}

export async function streamChat(
  message: string,
  conversationId: string | null,
  onChunk: (text: string) => void,
  onDone: (conversationId: string) => void,
  onError: (err: string) => void
): Promise<void> {
  const token = getAccessToken()
  let response: Response

  try {
    response = await fetch(`${BASE}/ai/chat`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({ message, conversationId }),
    })
  } catch (err) {
    onError('Network error — could not connect')
    return
  }

  if (!response.ok) {
    onError(`Server error: ${response.status}`)
    return
  }

  const reader = response.body?.getReader()
  if (!reader) {
    onError('No response stream')
    return
  }

  const decoder = new TextDecoder()
  let newConversationId = conversationId ?? ''
  let buffer = ''

  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() ?? ''

      for (const line of lines) {
        if (!line.startsWith('data:')) continue
        const payload = line.slice(5).trim()
        if (!payload || payload === '[DONE]') {
          onDone(newConversationId)
          return
        }
        try {
          const event = JSON.parse(payload) as {
            type?: string
            text?: string
            conversationId?: string
          }
          if (event.conversationId) newConversationId = event.conversationId
          if (event.text) onChunk(event.text)
        } catch {
          // plain text delta
          onChunk(payload)
        }
      }
    }
    onDone(newConversationId)
  } catch (err) {
    onError('Stream read error')
  }
}

export async function getChatHistory(): Promise<ConversationSummary[]> {
  const token = getAccessToken()
  const response = await fetch(`${BASE}/ai/history`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
  if (!response.ok) return []
  const body = await response.json()
  return (body.data ?? []) as ConversationSummary[]
}
