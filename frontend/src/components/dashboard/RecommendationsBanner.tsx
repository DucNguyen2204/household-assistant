'use client'

import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Card } from '@/components/ui/Card'
import { Badge, severityVariant } from '@/components/ui/Badge'
import { recommendationsApi } from '@/lib/api/recommendations'
import type { RecommendationResponse } from '@/lib/types/recommendation'

interface Props {
  recommendations: RecommendationResponse[]
}

export function RecommendationsBanner({ recommendations }: Props) {
  const qc = useQueryClient()

  const dismiss = useMutation({
    mutationFn: (id: string) => recommendationsApi.dismiss(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['dashboard'] }),
  })

  if (recommendations.length === 0) return null

  return (
    <Card>
      <p className="text-sm font-semibold text-slate-700 mb-3">Insights</p>
      <div className="space-y-2">
        {recommendations.map((r) => (
          <div
            key={r.id}
            className="flex items-start gap-3 p-3 bg-slate-50 rounded-lg"
          >
            <Badge variant={severityVariant(r.severity)}>{r.severity}</Badge>
            <div className="flex-1 min-w-0">
              <p className="text-sm font-medium text-slate-800">{r.title}</p>
              <p className="text-xs text-slate-500 mt-0.5 line-clamp-2">{r.body}</p>
            </div>
            <button
              onClick={() => dismiss.mutate(r.id)}
              className="text-slate-300 hover:text-slate-500 text-sm flex-shrink-0"
              title="Dismiss"
            >
              ✕
            </button>
          </div>
        ))}
      </div>
    </Card>
  )
}
