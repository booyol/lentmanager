import { useEffect, useState } from 'react'
import { api } from '../api/client'
import { BottomNav } from '../components/BottomNav'
import type { PaymentRecordDto, UnitDto } from '../types'

export function ReviewPage() {
  const [items, setItems] = useState<PaymentRecordDto[]>([])
  const [activeUnits, setActiveUnits] = useState<UnitDto[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [openMenuId, setOpenMenuId] = useState<number | null>(null)

  const load = async () => {
    setLoading(true)
    setError(null)
    try {
      const [pending, unmatched, units] = await Promise.all([
        api.pendingReview(),
        api.unmatched(),
        api.getUnits(),
      ])
      setItems([...pending, ...unmatched])
      setActiveUnits(units.filter((u) => u.isActive))
    } catch (e) {
      setError(e instanceof Error ? e.message : '불러오지 못했습니다')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const assign = async (paymentId: number, unitId: number) => {
    try {
      await api.assignPayment(paymentId, unitId)
      setOpenMenuId(null)
      load()
    } catch (e) {
      setError(e instanceof Error ? e.message : '매칭 지정에 실패했습니다')
    }
  }

  return (
    <div className="app-shell">
      <div className="top-bar">
        <h1 style={{ fontSize: 20 }}>매칭 확인</h1>
      </div>

      {error && <p className="error-text">{error}</p>}
      {loading && <p className="empty-state">불러오는 중...</p>}
      {!loading && items.length === 0 && <p className="empty-state">확인이 필요한 입금 내역이 없습니다.</p>}

      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        {items.map((payment) => (
          <div key={payment.id} className="card">
            <div style={{ fontWeight: 600 }}>
              {payment.depositorName} · {payment.amount.toLocaleString()}원
            </div>
            <div style={{ fontSize: 13, color: 'var(--color-text-secondary)' }}>
              {new Date(payment.receivedAt).toLocaleString('ko-KR')} · {payment.bankName ?? '은행 미상'}
            </div>
            {payment.matchNote && (
              <div style={{ fontSize: 13, color: 'var(--color-status-overdue)', marginTop: 6 }}>{payment.matchNote}</div>
            )}
            <div style={{ marginTop: 10, position: 'relative' }}>
              <button
                className="icon-button"
                style={{ border: '1px solid var(--color-primary)', borderRadius: 10, color: 'var(--color-primary)' }}
                onClick={() => setOpenMenuId(openMenuId === payment.id ? null : payment.id)}
              >
                세대 지정
              </button>
              {openMenuId === payment.id && (
                <div
                  style={{
                    position: 'absolute',
                    top: '110%',
                    left: 0,
                    background: 'var(--color-surface)',
                    borderRadius: 12,
                    boxShadow: '0 4px 16px rgba(0,0,0,0.12)',
                    zIndex: 5,
                    minWidth: 180,
                  }}
                >
                  {activeUnits.length === 0 && <div style={{ padding: 10 }}>등록된 세대가 없습니다</div>}
                  {activeUnits.map((unit) => (
                    <div
                      key={unit.id}
                      style={{ padding: 10, cursor: 'pointer' }}
                      onClick={() => assign(payment.id, unit.id)}
                    >
                      {unit.roomNumber} ({unit.tenantName})
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        ))}
      </div>

      <BottomNav />
    </div>
  )
}
