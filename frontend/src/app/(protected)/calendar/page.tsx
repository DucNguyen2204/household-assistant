'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { calendarApi } from '@/lib/api/calendar'
import type { CalendarEventResponse, CalendarEventRequest, EventType } from '@/lib/types/calendar'
import { cn } from '@/lib/utils/cn'

const EVENT_COLORS: Record<EventType, string> = {
  APPOINTMENT: 'bg-blue-100 border-blue-300 text-blue-800',
  KIDS_ACTIVITY: 'bg-yellow-100 border-yellow-300 text-yellow-800',
  FAMILY: 'bg-green-100 border-green-300 text-green-800',
  REMINDER: 'bg-purple-100 border-purple-300 text-purple-800',
}

function formatTime(iso: string) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
}

function formatDate(iso: string) {
  return new Date(iso).toLocaleDateString([], { weekday: 'short', month: 'short', day: 'numeric' })
}

function EventCard({ event, onDelete }: { event: CalendarEventResponse; onDelete: (id: string) => void }) {
  return (
    <div className={cn('p-3 rounded-lg border', EVENT_COLORS[event.type])}>
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0">
          <p className="font-medium text-sm truncate">{event.title}</p>
          <p className="text-xs mt-0.5 opacity-75">
            {formatDate(event.startTime)} {!event.allDay && `· ${formatTime(event.startTime)}`}
            {event.endTime && ` – ${formatTime(event.endTime)}`}
          </p>
          {event.location && <p className="text-xs opacity-60 mt-0.5">📍 {event.location}</p>}
          {event.rrule && <p className="text-xs opacity-60 mt-0.5">↻ Recurring</p>}
        </div>
        <button
          onClick={() => onDelete(event.id)}
          className="text-xs opacity-50 hover:opacity-100 flex-shrink-0"
        >
          ✕
        </button>
      </div>
    </div>
  )
}

function AddEventForm({ onSave, onCancel }: { onSave: (data: CalendarEventRequest) => void; onCancel: () => void }) {
  const [title, setTitle] = useState('')
  const [type, setType] = useState<EventType>('FAMILY')
  const [startTime, setStartTime] = useState('')
  const [endTime, setEndTime] = useState('')
  const [location, setLocation] = useState('')

  function submit(e: React.FormEvent) {
    e.preventDefault()
    if (!title || !startTime) return
    onSave({ type, title, startTime: new Date(startTime).toISOString(), endTime: endTime ? new Date(endTime).toISOString() : undefined, location: location || undefined })
  }

  return (
    <form onSubmit={submit} className="p-4 bg-white rounded-xl border border-slate-200 space-y-3">
      <h3 className="font-semibold text-slate-800">New Event</h3>
      <select
        value={type}
        onChange={(e) => setType(e.target.value as EventType)}
        className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
      >
        {(['FAMILY', 'APPOINTMENT', 'KIDS_ACTIVITY', 'REMINDER'] as EventType[]).map((t) => (
          <option key={t} value={t}>{t.replace('_', ' ')}</option>
        ))}
      </select>
      <input
        type="text" placeholder="Title" value={title} onChange={(e) => setTitle(e.target.value)} required
        className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
      />
      <div className="grid grid-cols-2 gap-2">
        <div>
          <label className="text-xs text-slate-500 mb-1 block">Start</label>
          <input type="datetime-local" value={startTime} onChange={(e) => setStartTime(e.target.value)} required
            className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500" />
        </div>
        <div>
          <label className="text-xs text-slate-500 mb-1 block">End (optional)</label>
          <input type="datetime-local" value={endTime} onChange={(e) => setEndTime(e.target.value)}
            className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500" />
        </div>
      </div>
      <input
        type="text" placeholder="Location (optional)" value={location} onChange={(e) => setLocation(e.target.value)}
        className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
      />
      <div className="flex gap-2 justify-end">
        <button type="button" onClick={onCancel} className="text-sm text-slate-500 hover:text-slate-700 px-3 py-1.5">Cancel</button>
        <button type="submit" className="text-sm bg-blue-600 text-white px-4 py-1.5 rounded-lg hover:bg-blue-700">Save</button>
      </div>
    </form>
  )
}

export default function CalendarPage() {
  const queryClient = useQueryClient()
  const [showForm, setShowForm] = useState(false)

  const now = new Date()
  const from = new Date(now.getFullYear(), now.getMonth(), 1).toISOString()
  const to = new Date(now.getFullYear(), now.getMonth() + 2, 1).toISOString()

  const { data: events = [], isLoading } = useQuery({
    queryKey: ['calendar-events', from, to],
    queryFn: () => calendarApi.list(from, to),
  })

  const createMutation = useMutation({
    mutationFn: calendarApi.create,
    onSuccess: () => { queryClient.invalidateQueries({ queryKey: ['calendar-events'] }); setShowForm(false) },
  })

  const deleteMutation = useMutation({
    mutationFn: calendarApi.remove,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['calendar-events'] }),
  })

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-slate-900">Calendar</h1>
        <button
          onClick={() => setShowForm(true)}
          className="text-sm bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700 transition-colors"
        >
          + Event
        </button>
      </div>

      {showForm && (
        <AddEventForm
          onSave={(data) => createMutation.mutate(data)}
          onCancel={() => setShowForm(false)}
        />
      )}

      {isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 3 }).map((_, i) => (
            <div key={i} className="h-16 bg-slate-200 rounded-lg animate-pulse" />
          ))}
        </div>
      ) : events.length === 0 ? (
        <div className="text-center py-12 text-slate-400">No upcoming events</div>
      ) : (
        <div className="space-y-2">
          {events.map((event) => (
            <EventCard key={event.id} event={event} onDelete={(id) => deleteMutation.mutate(id)} />
          ))}
        </div>
      )}
    </div>
  )
}
