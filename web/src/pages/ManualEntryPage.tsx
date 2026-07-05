import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../api/client'
import { MonthSelector, currentYearMonth } from '../components/MonthSelector'
import type { UnitDto } from '../types'

export function ManualEntryPage() {
  const navigate = useNavigate()
  const [activeUnits, setActiveUnits] = useState<UnitDto[]>([])
  const [selectedUnitId, setSelectedUnitId] = useState<number | null>(null)
  const [yearMonth, setYearMonth] = useState(currentYearMonth())
  const [amount, setAmount] = useState('')
  const [note, setNote] = useState('')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.getUnits().then((units) => {
      const active = units.filter((u) => u.isActive)
      setActiveUnits(active)
      if (active.length > 0) setSelectedUnitId(active[0].id)
    })
  }, [])

  const handleSave = async () => {
    const amt = Number(amount)
    if (!selectedUnitId || !amt) {
      setError('세대와 입금액을 확인해주세요')
      return
    }
    try {
      await api.manualEntry(selectedUnitId, amt, yearMonth, note.trim() || null)
      navigate('/')
    } catch (e) {
      setError(e instanceof Error ? e.message : '저장하지 못했습니다')
    }
  }

  return (
    <div className="app-shell">
      <div className="top-bar">
        <button className="icon-button" onClick={() => navigate(-1)}>
          ←
        </button>
        <h1 style={{ fontSize: 18 }}>입금 수동 입력</h1>
        <div style={{ width: 32 }} />
      </div>

      <div className="form-field">
        <label>세대</label>
        <select
          value={selectedUnitId ?? ''}
          onChange={(e) => setSelectedUnitId(Number(e.target.value))}
        >
          {activeUnits.length === 0 && <option value="">등록된 세대가 없습니다</option>}
          {activeUnits.map((unit) => (
            <option key={unit.id} value={unit.id}>
              {unit.roomNumber} ({unit.tenantName})
            </option>
          ))}
        </select>
      </div>

      <div className="form-field">
        <label>어느 달 월세인가요</label>
        <MonthSelector selected={yearMonth} onSelect={setYearMonth} />
      </div>

      <div className="form-field">
        <label>입금액 (원)</label>
        <input value={amount} onChange={(e) => setAmount(e.target.value.replace(/\D/g, ''))} inputMode="numeric" />
      </div>

      <div className="form-field">
        <label>메모 (예: 현금 수령)</label>
        <input value={note} onChange={(e) => setNote(e.target.value)} />
      </div>

      {error && <p className="error-text">{error}</p>}

      <button className="primary-button" onClick={handleSave} style={{ marginTop: 16 }}>
        저장
      </button>
    </div>
  )
}
