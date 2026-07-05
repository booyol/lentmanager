import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

export function LoginPage() {
  const { login, loading, error } = useAuth()
  const navigate = useNavigate()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    await login(username, password)
    navigate('/')
  }

  return (
    <div className="login-page">
      <h1 style={{ fontSize: 26, fontWeight: 800, marginBottom: 4 }}>월세관리</h1>
      <p style={{ color: 'var(--color-text-secondary)', marginBottom: 24 }}>계정으로 로그인하세요</p>
      <form onSubmit={handleSubmit}>
        <div className="form-field">
          <label>아이디</label>
          <input value={username} onChange={(e) => setUsername(e.target.value)} autoFocus />
        </div>
        <div className="form-field">
          <label>비밀번호</label>
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} />
        </div>
        {error && <p className="error-text">{error}</p>}
        <button className="primary-button" type="submit" disabled={loading} style={{ marginTop: 12 }}>
          {loading ? '로그인 중...' : '로그인'}
        </button>
      </form>
    </div>
  )
}
