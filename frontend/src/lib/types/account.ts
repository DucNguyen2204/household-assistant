export type AccountType = 'CHECKING' | 'SAVINGS' | 'CASH' | 'CREDIT'

export interface AccountResponse {
  id: string
  name: string
  type: AccountType
  initialBalance: number
  currency: string
}

export interface CreateAccountRequest {
  name: string
  type: AccountType
  initialBalance: number
  currency?: string
}

export interface UpdateAccountRequest {
  name?: string
  type?: AccountType
  initialBalance?: number
}
