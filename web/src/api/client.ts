import type { LoginResponse, PaymentRecordDto, UnitDto, UnitMonthlyTotalDto } from '../types'

const TOKEN_KEY = 'lentmanager_token'

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message)
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  const token = getToken()
  if (token) headers['Authorization'] = `Bearer ${token}`

  const response = await fetch(path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })

  if (!response.ok) {
    const text = await response.text()
    throw new ApiError(response.status, text || `요청 실패 (${response.status})`)
  }

  if (response.status === 204) return undefined as T
  return (await response.json()) as T
}

export const api = {
  login: (username: string, password: string) =>
    request<LoginResponse>('POST', '/api/auth/login', { username, password }),

  getUnits: () => request<UnitDto[]>('GET', '/api/units'),
  createUnit: (dto: Omit<UnitDto, 'id'>) => request<UnitDto>('POST', '/api/units', dto),
  updateUnit: (id: number, dto: UnitDto) => request<UnitDto>('PUT', `/api/units/${id}`, dto),
  deleteUnit: (id: number) => request<void>('DELETE', `/api/units/${id}`),

  monthlyTotals: (yearMonth: string) =>
    request<UnitMonthlyTotalDto[]>('GET', `/api/payments/monthly-totals?yearMonth=${yearMonth}`),
  pendingReview: () => request<PaymentRecordDto[]>('GET', '/api/payments/pending-review'),
  unmatched: () => request<PaymentRecordDto[]>('GET', '/api/payments/unmatched'),
  assignPayment: (id: number, unitId: number) =>
    request<PaymentRecordDto>('PATCH', `/api/payments/${id}/assign`, { unitId }),
  manualEntry: (unitId: number, amount: number, yearMonth: string, note: string | null) =>
    request<PaymentRecordDto>('POST', '/api/payments/manual-entry', { unitId, amount, yearMonth, note }),
}
