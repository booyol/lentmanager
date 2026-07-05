// docs/API.md와 1:1로 맞춘다. 서버 DTO(server/.../dto)와 모양이 같다.

export type MatchStatus = 'AUTO_MATCHED' | 'MANUALLY_MATCHED' | 'PENDING_REVIEW' | 'UNMATCHED' | 'MANUAL_ENTRY'

export interface UnitDto {
  id: number
  roomNumber: string
  tenantName: string
  monthlyRent: number
  dueDay: number
  isActive: boolean
  memo: string | null
  aliases: string[]
}

export interface PaymentRecordDto {
  id: number
  unitId: number | null
  amount: number
  depositorName: string
  bankName: string | null
  receivedAt: number
  targetYearMonth: string
  rawSmsText: string
  matchStatus: MatchStatus
  matchNote: string | null
}

export interface UnitMonthlyTotalDto {
  unitId: number
  total: number
}

export interface LoginResponse {
  token: string
  expiresAt: number
}
