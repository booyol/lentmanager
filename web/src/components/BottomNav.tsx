import { useNavigate, useLocation } from 'react-router-dom'

const destinations = [
  { path: '/', label: '홈', icon: '🏠' },
  { path: '/units', label: '세대관리', icon: '👥' },
  { path: '/review', label: '확인대기', icon: '📋' },
]

export function BottomNav() {
  const navigate = useNavigate()
  const location = useLocation()

  return (
    <>
      <nav className="bottom-nav">
        {destinations.map((dest) => (
          <button
            key={dest.path}
            className={`nav-item ${location.pathname === dest.path ? 'active' : ''}`}
            onClick={() => navigate(dest.path)}
          >
            <span>{dest.icon}</span>
            <span>{dest.label}</span>
          </button>
        ))}
      </nav>
      <button className="fab" onClick={() => navigate('/manual-entry')} aria-label="입금 수동 입력">
        +
      </button>
    </>
  )
}
