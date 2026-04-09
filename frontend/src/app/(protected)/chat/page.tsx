'use client'

import { useState, useRef, useEffect } from 'react'
import { streamChat, type ChatMessage } from '@/lib/api/chat'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { cn } from '@/lib/utils/cn'

export default function ChatPage() {
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [input, setInput] = useState('')
  const [streaming, setStreaming] = useState(false)
  const [conversationId, setConversationId] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const scrollRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    scrollRef.current?.scrollTo({ top: scrollRef.current.scrollHeight, behavior: 'smooth' })
  }, [messages])

  async function send() {
    const text = input.trim()
    if (!text || streaming) return

    setInput('')
    setError(null)
    setMessages((prev) => [...prev, { role: 'user', content: text }])

    let assistantContent = ''
    setMessages((prev) => [...prev, { role: 'assistant', content: '' }])
    setStreaming(true)

    await streamChat(
      text,
      conversationId,
      (chunk) => {
        assistantContent += chunk
        setMessages((prev) => {
          const updated = [...prev]
          updated[updated.length - 1] = { role: 'assistant', content: assistantContent }
          return updated
        })
      },
      (newId) => {
        setConversationId(newId)
        setStreaming(false)
      },
      (err) => {
        setError(err)
        setStreaming(false)
        setMessages((prev) => prev.slice(0, -1)) // remove empty assistant message
      }
    )
  }

  function handleKey(e: React.KeyboardEvent<HTMLTextAreaElement>) {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      send()
    }
  }

  return (
    <div className="flex flex-col h-[calc(100vh-120px)] max-w-2xl mx-auto">
      <Card padding="none" className="flex flex-col flex-1 overflow-hidden">
        {/* Header */}
        <div className="px-5 py-4 border-b border-slate-100 flex items-center justify-between">
          <div>
            <p className="font-semibold text-slate-800">Finance Assistant AI</p>
            <p className="text-xs text-slate-400">Ask anything about your finances</p>
          </div>
          {conversationId && (
            <button
              onClick={() => { setMessages([]); setConversationId(null) }}
              className="text-xs text-slate-400 hover:text-slate-600"
            >
              New chat
            </button>
          )}
        </div>

        {/* Messages */}
        <div ref={scrollRef} className="flex-1 overflow-y-auto p-5 space-y-4">
          {messages.length === 0 && (
            <div className="text-center py-12">
              <p className="text-2xl mb-2">✦</p>
              <p className="text-slate-500 text-sm">
                Ask me about your spending patterns, budget tips, or financial goals.
              </p>
            </div>
          )}
          {messages.map((m, i) => (
            <div
              key={i}
              className={cn('flex', m.role === 'user' ? 'justify-end' : 'justify-start')}
            >
              <div
                className={cn(
                  'max-w-[80%] rounded-2xl px-4 py-2.5 text-sm',
                  m.role === 'user'
                    ? 'bg-blue-600 text-white rounded-br-sm'
                    : 'bg-slate-100 text-slate-800 rounded-bl-sm'
                )}
              >
                {m.content || (streaming && i === messages.length - 1 ? (
                  <span className="inline-flex gap-1">
                    <span className="w-1.5 h-1.5 bg-slate-400 rounded-full animate-bounce" style={{ animationDelay: '0ms' }} />
                    <span className="w-1.5 h-1.5 bg-slate-400 rounded-full animate-bounce" style={{ animationDelay: '150ms' }} />
                    <span className="w-1.5 h-1.5 bg-slate-400 rounded-full animate-bounce" style={{ animationDelay: '300ms' }} />
                  </span>
                ) : '')}
              </div>
            </div>
          ))}
        </div>

        {/* Error */}
        {error && (
          <p className="text-xs text-rose-500 px-5 pb-2">{error}</p>
        )}

        {/* Input */}
        <div className="px-4 py-4 border-t border-slate-100">
          <div className="flex gap-2">
            <textarea
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKey}
              disabled={streaming}
              rows={1}
              placeholder="Ask about your finances… (Enter to send)"
              className="flex-1 border border-slate-300 rounded-xl px-3 py-2 text-sm resize-none focus:outline-none focus:ring-2 focus:ring-blue-500 disabled:opacity-50"
            />
            <Button onClick={send} loading={streaming} disabled={!input.trim()}>
              Send
            </Button>
          </div>
          <p className="text-xs text-slate-400 mt-1.5 px-1">Shift+Enter for new line</p>
        </div>
      </Card>
    </div>
  )
}
