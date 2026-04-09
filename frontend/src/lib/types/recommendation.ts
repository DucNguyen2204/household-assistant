export type RecommendationSeverity = 'INFO' | 'WARNING' | 'ALERT'

export interface RecommendationResponse {
  id: string
  type: string
  title: string
  body: string
  severity: RecommendationSeverity
  generatedAt: string
  expiresAt: string
  dismissedAt?: string
}
