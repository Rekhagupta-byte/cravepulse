import { useState } from 'react'
import { useSearchParams, Link } from 'react-router-dom'
import api, { getApiError } from '../api/client'

export default function ForgotResetPasswordPage() {
  const [params] = useSearchParams()
  const token = params.get('token')

  const [email, setEmail] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const handleForgot = async (e) => {
    e.preventDefault()
    setError('')
    setMessage('')
    try {
      const res = await api.post('/auth/forgot-password', { email })
      setMessage(res.data.message)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const handleReset = async (e) => {
    e.preventDefault()
    setError('')
    setMessage('')
    try {
      const res = await api.post('/auth/reset-password', { token, newPassword })
      setMessage(res.data.message)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  return (
    <div className="mx-auto max-w-md px-4 py-12">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h1 className="text-xl font-bold text-slate-900">
          {token ? 'Set a new password' : 'Reset your password'}
        </h1>
        {message && (
          <div className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-700">
            {message}
          </div>
        )}
        {error && (
          <div className="mt-4 rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        {token ? (
          <form onSubmit={handleReset} className="mt-4 space-y-4">
            <input
              type="password"
              required
              placeholder="New password (8+ chars, letter + number)"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <button className="w-full rounded-xl bg-brand-500 py-2.5 text-sm font-semibold text-white">
              Update Password
            </button>
          </form>
        ) : (
          <form onSubmit={handleForgot} className="mt-4 space-y-4">
            <input
              type="email"
              required
              placeholder="Your account email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <button className="w-full rounded-xl bg-brand-500 py-2.5 text-sm font-semibold text-white">
              Send Reset Link
            </button>
          </form>
        )}

        <p className="mt-4 text-center text-xs text-slate-600">
          <Link to="/login" className="text-brand-600 hover:underline">
            Back to Sign in
          </Link>
        </p>
      </div>
    </div>
  )
}
