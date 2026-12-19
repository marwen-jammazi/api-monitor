import { Link } from 'react-router-dom'
import { useAuth } from '../authContext'

export default function Topbar() {
  const { logout, isGuest } = useAuth()
  return (
    <header className="topbar">
      <Link to="/" className="brand">API Monitor</Link>
      <div className="topbar-right">
        {isGuest && <span className="badge">Demo account</span>}
        <button className="button" onClick={logout}>Log out</button>
      </div>
    </header>
  )
}