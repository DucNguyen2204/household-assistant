'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { householdApi } from '@/lib/api/household'
import type { ChildProfileResponse, CreateChildProfileRequest } from '@/lib/types/household'

function ChildCard({ child }: { child: ChildProfileResponse }) {
  return (
    <div className="p-4 bg-white rounded-xl border border-slate-200">
      <div className="flex items-center gap-3">
        <div className="w-10 h-10 rounded-full bg-yellow-100 flex items-center justify-center text-yellow-700 font-bold text-lg">
          {child.name[0]}
        </div>
        <div>
          <p className="font-semibold text-slate-800">{child.name}</p>
          <p className="text-xs text-slate-500">
            {child.birthDate ? `Born ${child.birthDate}` : 'No birth date'} · {child.pointsBalance} pts
          </p>
        </div>
      </div>
    </div>
  )
}

function AddChildForm({ onSave, onCancel }: {
  onSave: (data: CreateChildProfileRequest) => void
  onCancel: () => void
}) {
  const [name, setName] = useState('')
  const [birthDate, setBirthDate] = useState('')

  function submit(e: React.FormEvent) {
    e.preventDefault()
    if (!name.trim()) return
    onSave({ name: name.trim(), birthDate: birthDate || null, avatarUrl: null })
  }

  return (
    <form onSubmit={submit} className="p-4 bg-white rounded-xl border border-slate-200 space-y-3">
      <h3 className="font-semibold text-slate-800">Add Child Profile</h3>
      <input
        autoFocus type="text" placeholder="Name" value={name} onChange={(e) => setName(e.target.value)} required
        className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
      />
      <div>
        <label className="text-xs text-slate-500 mb-1 block">Birth date (optional)</label>
        <input type="date" value={birthDate} onChange={(e) => setBirthDate(e.target.value)}
          className="w-full text-sm border border-slate-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-blue-500" />
      </div>
      <div className="flex gap-2 justify-end">
        <button type="button" onClick={onCancel} className="text-sm text-slate-500 px-3 py-1.5">Cancel</button>
        <button type="submit" className="text-sm bg-blue-600 text-white px-4 py-1.5 rounded-lg hover:bg-blue-700">Save</button>
      </div>
    </form>
  )
}

export default function MembersPage() {
  const queryClient = useQueryClient()
  const [showAddChild, setShowAddChild] = useState(false)

  const { data: household } = useQuery({
    queryKey: ['household'],
    queryFn: householdApi.get,
  })

  const { data: members = [] } = useQuery({
    queryKey: ['household-members'],
    queryFn: householdApi.listMembers,
  })

  const { data: children = [] } = useQuery({
    queryKey: ['children'],
    queryFn: householdApi.listChildren,
  })

  const addChildMutation = useMutation({
    mutationFn: householdApi.addChild,
    onSuccess: () => { queryClient.invalidateQueries({ queryKey: ['children'] }); setShowAddChild(false) },
  })

  return (
    <div className="space-y-8 max-w-2xl">
      <h1 className="text-2xl font-bold text-slate-900">Household Members</h1>

      {household && (
        <div className="p-4 bg-blue-50 border border-blue-200 rounded-xl">
          <p className="text-sm font-semibold text-blue-800">{household.name}</p>
          <p className="text-xs text-blue-600 mt-0.5">Invite code: <span className="font-mono font-bold">{household.inviteCode}</span></p>
        </div>
      )}

      <section>
        <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide mb-3">Adults</h2>
        <div className="space-y-2">
          {members.map((member) => (
            <div key={member.userId} className="flex items-center gap-3 p-4 bg-white rounded-xl border border-slate-200">
              <div className="w-10 h-10 rounded-full bg-blue-100 flex items-center justify-center text-blue-700 font-bold text-lg">
                {member.displayName[0]}
              </div>
              <div>
                <p className="font-semibold text-slate-800">{member.displayName}</p>
                <p className="text-xs text-slate-500">Parent · Joined {new Date(member.joinedAt).toLocaleDateString()}</p>
              </div>
            </div>
          ))}
        </div>
      </section>

      <section>
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide">Children</h2>
          <button
            onClick={() => setShowAddChild(true)}
            className="text-sm text-blue-600 hover:text-blue-700"
          >
            + Add child
          </button>
        </div>

        {showAddChild && <div className="mb-3"><AddChildForm onSave={(data) => addChildMutation.mutate(data)} onCancel={() => setShowAddChild(false)} /></div>}

        <div className="space-y-2">
          {children.map((child) => <ChildCard key={child.id} child={child} />)}
          {children.length === 0 && !showAddChild && (
            <p className="text-sm text-slate-400 py-4 text-center">No child profiles yet</p>
          )}
        </div>
      </section>
    </div>
  )
}
