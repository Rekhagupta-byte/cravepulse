import { Link, useNavigate } from 'react-router-dom'
import { Flame, ShoppingBag, LogOut, User } from 'lucide-react'
import { useAuth } from '../context/AuthContext'

export default function Navbar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3">
        <Link to="/" className="flex items-center gap-2 text-xl font-bold text-slate-900">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-500 text-white">
            <Flame className="h-5 w-5" />
          </span>
          <span>CravePulse</span>
        </Link>

        <nav className="flex items-center gap-4 text-sm font-medium">
          <Link to="/" className="text-slate-600 hover:text-brand-600">
            Explore
          </Link>

          {user?.role === 'CUSTOMER' && (
            <>
              <Link to="/orders" className="text-slate-600 hover:text-brand-600">
                My Orders
              </Link>
              <Link
                to="/cart"
                className="inline-flex items-center gap-1.5 rounded-lg bg-brand-50 px-3 py-1.5 text-brand-700 hover:bg-brand-100"
              >
                <ShoppingBag className="h-4 w-4" />
                Cart
              </Link>
            </>
          )}

          {user?.role === 'RESTAURANT_OWNER' && (
            <Link to="/owner" className="text-slate-600 hover:text-brand-600">
              Restaurant Dashboard
            </Link>
          )}

          {user?.role === 'DELIVERY_PARTNER' && (
            <Link to="/delivery" className="text-slate-600 hover:text-brand-600">
              Delivery Hub
            </Link>
          )}

          {user?.role === 'ADMIN' && (
            <Link to="/admin" className="text-slate-600 hover:text-brand-600">
              Admin Console
            </Link>
          )}

          {user ? (
            <div className="flex items-center gap-3 border-l border-slate-200 pl-4">
              <span className="hidden items-center gap-1.5 text-slate-700 sm:inline-flex">
                <User className="h-4 w-4 text-slate-400" />
                {user.name}
              </span>
              <button
                onClick={handleLogout}
                className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs text-slate-600 hover:bg-slate-100"
              >
                <LogOut className="h-3.5 w-3.5" />
                Logout
              </button>
            </div>
          ) : (
            <div className="flex items-center gap-2">
              <Link to="/login" className="rounded-lg px-3 py-1.5 text-slate-700 hover:bg-slate-100">
                Sign in
              </Link>
              <Link
                to="/register"
                className="rounded-lg bg-brand-500 px-3 py-1.5 text-white hover:bg-brand-600"
              >
                Sign up
              </Link>
            </div>
          )}
        </nav>
      </div>
    </header>
  )
}
