import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../api/client'
import { BottomNav } from '../components/BottomNav'
import type { UnitDto } from '../types'

export function UnitsPage() {
  const navigate = useNavigate()
  const [units, setUnits] = useState<UnitDto[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [pendingDelete, setPendingDelete] = useState<UnitDto | null>(null)

  const load = async () => {
    setLoading(true)
    setError(null)
    try {
      const list = await api.getUnits()
      setUnits(list.sort((a, b) => a.roomNumber.localeCompare(b.roomNumber)))
    } catch (e) {
      setError(e instanceof Error ? e.message : '세대 목록을 불러오지 못했습니다')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const handleDelete = async () => {
    if (!pendingDelete) return
    try {
      await api.deleteUnit(pendingDelete.id)
      setPendingDelete(null)
      load()
    } catch (e) {
      setError(e instanceof Error ? e.message : '삭제하지 못했습니다')
    }
  }

  return (
    <div className="app-shell">
      <div className="top-bar">
        <h1 style={{ fontSize: 20 }}>세대관리</h1>
        <button className="icon-button" onClick={() => navigate('/units/new')} title="세대 추가">
          ＋
        </button>
      </div>

      {error && <p className="error-text">{error}</p>}
      {loading && <p className="empty-state">불러오는 중...</p>}
      {!loading && units.length === 0 && (
        <p className="empty-state">등록된 세대가 없습니다. 오른쪽 위 + 버튼으로 추가하세요.</p>
      )}

      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        {units.map((unit) => (
          <div key={unit.id} className="card" style={{ display: 'flex', justifyContent: 'space-between' }}>
            <div onClick={() => navigate(`/units/${unit.id}`)} style={{ cursor: 'pointer', flex: 1 }}>
              <div style={{ fontWeight: 600 }}>
                {unit.roomNumber} {!unit.isActive && <span style={{ color: 'var(--color-status-unpaid)', fontSize: 12 }}>  비활성</span>}
              </div>
              <div style={{ fontSize: 13, color: 'var(--color-text-secondary)' }}>
                {unit.tenantName} · 월세 {unit.monthlyRent.toLocaleString()}원 · 매월 {unit.dueDay}일
              </div>
              {unit.aliases.length > 0 && (
                <div style={{ fontSize: 13, color: 'var(--color-text-secondary)' }}>
                  입금자명: {unit.aliases.join(', ')}
                </div>
              )}
            </div>
            <button className="icon-button" onClick={() => setPendingDelete(unit)} title="삭제">
              🗑
            </button>
          </div>
        ))}
      </div>

      {pendingDelete && (
        <div className="modal-backdrop" onClick={() => setPendingDelete(null)}>
          <div className="card" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 320, margin: '30vh auto' }}>
            <h3>{pendingDelete.roomNumber} 삭제</h3>
            <p style={{ fontSize: 14, color: 'var(--color-text-secondary)' }}>
              세대 정보와 입금 매칭 기록이 함께 영향을 받을 수 있습니다. 삭제할까요?
            </p>
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
              <button className="icon-button" onClick={() => setPendingDelete(null)}>
                취소
              </button>
              <button className="icon-button" style={{ color: 'var(--color-status-overdue)' }} onClick={handleDelete}>
                삭제
              </button>
            </div>
          </div>
        </div>
      )}

      <BottomNav />
    </div>
  )
}
