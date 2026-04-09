'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { recommendationsApi } from '@/lib/api/recommendations'
import { Card } from '@/components/ui/Card'
import { Badge, severityVariant } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { PageSpinner } from '@/components/ui/Spinner'
import { formatInstant } from '@/lib/utils/date'

const SEVERITY_ORDER = { ALERT: 0, WARNING: 1, INFO: 2 } as const

export default function RecommendationsPage() {
  const qc = useQueryClient()
  const { data: recs = [], isLoading } = useQuery({
    queryKey: ['recommendations'],
    queryFn: recommendationsApi.list,
  })

  const dismiss = useMutation({
    mutationFn: recommendationsApi.dismiss,
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: ['recommendations'] })
      const prev = qc.getQueryData(['recommendations'])
      qc.setQueryData(
        ['recommendations'],
        (old: typeof recs) => old.filter((r) => r.id !== id)
      )
      return { prev }
    },
    onError: (_err, _id, ctx) => {
      qc.setQueryData(['recommendations'], ctx?.prev)
    },
    onSettled: () => qc.invalidateQueries({ queryKey: ['recommendations'] }),
  })

  if (isLoading) return <PageSpinner />

  const sorted = [...recs].sort(
    (a, b) =>
      (SEVERITY_ORDER[a.severity] ?? 3) - (SEVERITY_ORDER[b.severity] ?? 3)
  )

  return (
    <div className="space-y-4 max-w-2xl">
      {sorted.length === 0 ? (
        <div className="text-center py-16">
          <p className="text-3xl mb-3">✓</p>
          <p className="text-slate-600 font-medium">No active recommendations</p>
          <p className="text-slate-400 text-sm mt-1">
            Your finances look healthy — check back tomorrow.
          </p>
        </div>
      ) : (
        sorted.map((r) => (
          <Card key={r.id}>
            <div className="flex items-start justify-between gap-4">
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2 mb-1">
                  <Badge variant={severityVariant(r.severity)}>{r.severity}</Badge>
                  <span className="text-xs text-slate-400">{formatInstant(r.generatedAt)}</span>
                </div>
                <p className="font-semibold text-slate-800">{r.title}</p>
                <p className="text-sm text-slate-600 mt-1">{r.body}</p>
              </div>
              <Button
                size="sm"
                variant="ghost"
                onClick={() => dismiss.mutate(r.id)}
                loading={dismiss.isPending}
              >
                Dismiss
              </Button>
            </div>
          </Card>
        ))
      )}
    </div>
  )
}
