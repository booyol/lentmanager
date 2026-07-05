export type PaymentStatus = 'PAID' | 'UNPAID' | 'OVERDUE'

export function statusColor(status: PaymentStatus): string {
  switch (status) {
    case 'PAID':
      return 'var(--color-status-paid)'
    case 'UNPAID':
      return 'var(--color-status-unpaid)'
    case 'OVERDUE':
      return 'var(--color-status-overdue)'
  }
}

export function statusLabel(status: PaymentStatus): string {
  switch (status) {
    case 'PAID':
      return '완납'
    case 'UNPAID':
      return '미납'
    case 'OVERDUE':
      return '연체'
  }
}
