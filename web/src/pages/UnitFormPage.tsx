import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { api } from '../api/client'

export function UnitFormPage() {
  const { id } = useParams()
  const unitId = id && id !== 'new' ? Number(id) : 0
  const navigate = useNavigate()

  const [roomNumber, setRoomNumber] = useState('')
  const [tenantName, setTenantName] = useState('')
  const [monthlyRent, setMonthlyRent] = useState('')
  const [dueDay, setDueDay] = useState('5')
  const [aliases, setAliases] = useState('')
  const [isActive, setIsActive] = useState(true)
  const [memo, setMemo] = useState('')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (unitId === 0) return
    api.getUnits().then((units) => {
      const existing = units.find((u) => u.id === unitId)
      if (!existing) return
      setRoomNumber(existing.roomNumber)
      setTenantName(existing.tenantName)
      setMonthlyRent(String(existing.monthlyRent))
      setDueDay(String(existing.dueDay))
      setAliases(existing.aliases.join(', '))
      setIsActive(existing.isActive)
      setMemo(existing.memo ?? '')
    })
  }, [unitId])

  const handleSave = async () => {
    const rent = Number(monthlyRent)
    const day = Math.min(31, Math.max(1, Number(dueDay) || 5))
    if (!roomNumber.trim() || !tenantName.trim() || !rent) {
      setError('호수, 세입자명, 월세는 필수입니다')
      return
    }
    const dto = {
      id: unitId,
      roomNumber: roomNumber.trim(),
      tenantName: tenantName.trim(),
      monthlyRent: rent,
      dueDay: day,
      isActive,
      memo: memo.trim() || null,
      aliases: aliases.split(',').map((a) => a.trim()).filter(Boolean),
    }
    try {
      if (unitId === 0) {
        await api.createUnit(dto)
      } else {
        await api.updateUnit(unitId, dto)
      }
      navigate('/units')
    } catch (e) {
      setError(e instanceof Error ? e.message : '저장하지 못했습니다')
    }
  }

  return (
    <div className="app-shell">
      <div className="top-bar">
        <button className="icon-button" onClick={() => navigate('/units')}>
          ←
        </button>
        <h1 style={{ fontSize: 18 }}>{unitId === 0 ? '세대 추가' : '세대 수정'}</h1>
        <div style={{ width: 32 }} />
      </div>

      <div className="form-field">
        <label>호수 (예: 301호)</label>
        <input value={roomNumber} onChange={(e) => setRoomNumber(e.target.value)} />
      </div>
      <div className="form-field">
        <label>세입자명</label>
        <input value={tenantName} onChange={(e) => setTenantName(e.target.value)} />
      </div>
      <div className="form-field">
        <label>월세 (원)</label>
        <input
          value={monthlyRent}
          onChange={(e) => setMonthlyRent(e.target.value.replace(/\D/g, ''))}
          inputMode="numeric"
        />
      </div>
      <div className="form-field">
        <label>매월 납부일 (1~31)</label>
        <input
          value={dueDay}
          onChange={(e) => setDueDay(e.target.value.replace(/\D/g, '').slice(0, 2))}
          inputMode="numeric"
        />
      </div>
      <div className="form-field">
        <label>입금자명 (여러 명이면 쉼표로 구분)</label>
        <input value={aliases} onChange={(e) => setAliases(e.target.value)} placeholder="홍길동, 김영희" />
      </div>
      <div className="form-field">
        <label>메모 (선택)</label>
        <input value={memo} onChange={(e) => setMemo(e.target.value)} />
      </div>
      <div className="form-field" style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
        <label style={{ margin: 0 }}>현재 임대 중</label>
        <input type="checkbox" checked={isActive} onChange={(e) => setIsActive(e.target.checked)} style={{ width: 20, height: 20 }} />
      </div>

      {error && <p className="error-text">{error}</p>}

      <button className="primary-button" onClick={handleSave} style={{ marginTop: 16 }}>
        저장
      </button>
    </div>
  )
}
