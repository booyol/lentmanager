import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { BottomNav } from '../components/BottomNav'
import { MonthSelector, currentYearMonth } from '../components/MonthSelector'
import { ProgressRing } from '../components/ProgressRing'
import { type PaymentStatus, statusColor, statusLabel } from '../components/status'
import { computeUnitPaymentStatuses, type UnitPaymentStatus } from '../lib/paymentStatus'

export function DashboardPage() {
  const { logout } = useAuth()
  const navigate = useNavigate()

  const [yearMonth, setYearMonth] = useState(currentYearMonth())
  const [filter, setFilter] = useState<PaymentStatus | null>(null)
  const [statuses, setStatuses] = useState<UnitPaymentStatus[]>([])
  const [pendingCount, setPendingCount] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const load = async (ym: string) => {
    setLoading(true)
    setError(null)
    try {
      const [units, totals, pending, unmatched] = await Promise.all([
        api.getUnits(),
        api.monthlyTotals(ym),
        api.pendingReview(),
        api.unmatched(),
      ])
      const active = units.filter((u) => u.isActive)
      setStatuses(computeUnitPaymentStatuses(active, totals, ym))
      setPendingCount(pending.length + unmatched.length)
    } catch (e) {
      setError(e instanceof Error ? e.message : '데이터를 불러오지 못했습니다')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load(yearMonth)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [yearMonth])

  const filtered = filter ? statuses.filter((s) => s.status === filter) : statuses
  const paidCount = statuses.filter((s) => s.status === 'PAID').length
  const rate = statuses.length === 0 ? 0 : paidCount / statuses.length

  return (
    <div className="app-shell">
      <div className="top-bar">
        <h1>월세 현황</h1>
        <div>
          <button className="icon-button" onClick={() => navigate('/review')} title="확인 대기 항목">
            🔔{pendingCount > 0 ? ` ${pendingCount}` : ''}
          </button>
          <button className="icon-button" onClick={logout} title="로그아웃">
            ⎋
          </button>
        </div>
      </div>

      {error && <p className="error-text">{error}</p>}

      <MonthSelector selected={yearMonth} onSelect={setYearMonth} />

      <div className="summary-card">
        <div>
          <div style={{ opacity: 0.85, fontSize: 14 }}>이번 달 수납 현황</div>
          <div style={{ fontSize: 18, fontWeight: 700, marginTop: 4 }}>
            {paidCount} / {statuses.length} 세대 완납
          </div>
        </div>
        <ProgressRing progress={rate} color="#ffffff" label={`${Math.round(rate * 100)}%`} size={56} />
      </div>

      <div className="filter-row">
        <button
          className={`filter-chip ${filter === null ? 'selected' : ''}`}
          style={filter === null ? { background: 'var(--color-primary)' } : {}}
          onClick={() => setFilter(null)}
        >
          전체
        </button>
        {(['PAID', 'UNPAID', 'OVERDUE'] as PaymentStatus[]).map((s) => (
          <button
            key={s}
            className={`filter-chip ${filter === s ? 'selected' : ''}`}
            style={filter === s ? { background: statusColor(s) } : {}}
            onClick={() => setFilter(s)}
          >
            {statusLabel(s)}
          </button>
        ))}
      </div>

      {loading && <p className="empty-state">불러오는 중...</p>}
      {!loading && filtered.length === 0 && (
        <p className="empty-state">
          {statuses.length === 0 ? '등록된 세대가 없습니다. 세대관리에서 추가해주세요.' : '해당하는 세대가 없습니다.'}
        </p>
      )}
      {!loading && filtered.length > 0 && (
        <div className="unit-grid">
          {filtered.map((s) => (
            <div className="card unit-card" key={s.unit.id}>
              <div>
                <div style={{ fontWeight: 600 }}>{s.unit.roomNumber}</div>
                <div style={{ fontSize: 12, color: 'var(--color-text-secondary)' }}>{s.unit.tenantName}</div>
                <span
                  className="status-badge"
                  style={{ background: `${statusColor(s.status)}22`, color: statusColor(s.status) }}
                >
                  {statusLabel(s.status)}
                </span>
              </div>
              <ProgressRing progress={s.progress} color={statusColor(s.status)} label={`${Math.round(s.progress * 100)}%`} />
            </div>
          ))}
        </div>
      )}

      <BottomNav />
    </div>
  )
}
