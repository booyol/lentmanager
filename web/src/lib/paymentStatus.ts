import type { UnitDto, UnitMonthlyTotalDto } from '../types'
import type { PaymentStatus } from '../components/status'

export interface UnitPaymentStatus {
  unit: UnitDto
  paidAmount: number
  status: PaymentStatus
  progress: number
}

/** docs/DATA_MODEL.md의 완납/미납/연체 계산 로직 (Android domain/UnitPaymentStatus.kt와 동일). */
export function computeUnitPaymentStatuses(
  units: UnitDto[],
  totals: UnitMonthlyTotalDto[],
  yearMonth: string,
): UnitPaymentStatus[] {
  const totalByUnit = new Map(totals.map((t) => [t.unitId, t.total]))
  const now = new Date()
  const currentYearMonth = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
  const isPastMonth = yearMonth < currentYearMonth

  return units.map((unit) => {
    const paid = totalByUnit.get(unit.id) ?? 0
    const fullyPaid = paid >= unit.monthlyRent

    let status: PaymentStatus
    if (fullyPaid) {
      status = 'PAID'
    } else if (isPastMonth) {
      status = 'OVERDUE'
    } else if (yearMonth === currentYearMonth && now.getDate() > unit.dueDay) {
      status = 'OVERDUE'
    } else {
      status = 'UNPAID'
    }

    const progress = unit.monthlyRent <= 0 ? 0 : Math.min(1, Math.max(0, paid / unit.monthlyRent))

    return { unit, paidAmount: paid, status, progress }
  })
}
