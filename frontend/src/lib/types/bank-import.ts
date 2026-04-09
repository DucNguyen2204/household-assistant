export interface EmailConfigResponse {
  id: string
  bankName: string
  emailAddress: string
  imapHost: string
  imapPort: number
  subjectPattern: string
  enabled: boolean
  createdAt: string
}

export interface EmailConfigRequest {
  bankName: string
  emailAddress: string
  emailPassword: string
  imapHost: string
  imapPort: number
  subjectPattern: string
  enabled?: boolean
}

export type ImportStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'PARTIAL'

export interface StatementImportResponse {
  id: string
  emailConfigId: string
  bankName: string
  status: ImportStatus
  importedCount: number
  mergedCount: number
  failedCount: number
  triggeredAt: string
  completedAt: string | null
  errorMessage: string | null
}
