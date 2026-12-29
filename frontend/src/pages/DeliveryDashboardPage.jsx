import { useCallback, useEffect, useState } from 'react'
import api, { getApiError } from '../api/client'
import StatusBadge from '../components/StatusBadge'
import { useOrderSocket } from '../hooks/useOrderSocket'

export default function DeliveryDashboardPage() {
  const [profile, setProfile] = useState(null)
  const [ordersData, setOrdersData] = useState({ activeOrders: [], availableOrders: [] })
  const [codeInputs, setCodeInputs] = useState({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadAll = useCallback(async () => {
    setError('')
    try {
      const [profRes, ordRes] = await Promise.all([
        api.get('/delivery/profile'),
        api.get('/delivery/orders'),
      ])
      setProfile(profRes.data.data)
      setOrdersData(ordRes.data.data)
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadAll()
  }, [loadAll])

  useOrderSocket({
    topic: '/topic/delivery/ready',
    enabled: Boolean(profile?.online),
    onMessage: () => loadAll(),
    onReconnect: () => loadAll(),
  })

  const toggleOnline = async () => {
    setError('')
    try {
      await api.patch('/delivery/availability', { online: !profile.online })
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const acceptOrder = async (orderId) => {
    setError('')
    try {
      await api.post(`/delivery/orders/${orderId}/accept`)
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const pickupOrder = async (orderId) => {
    setError('')
    try {
      await api.post(`/delivery/orders/${orderId}/pickup`)
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const deliverOrder = async (orderId) => {
    setError('')
    try {
      await api.post(`/delivery/orders/${orderId}/deliver`, { deliveryCode: codeInputs[orderId] || '' })
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  if (loading) return <div className="mx-auto max-w-5xl px-4 py-12 text-slate-500">Loading delivery hub...</div>

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Delivery Partner Hub</h1>
          <p className="text-sm text-slate-500">
            Status: <StatusBadge status={profile?.approvalStatus} /> · Total Earnings:{' '}
            <strong>₹{Number(profile?.totalEarnings || 0).toFixed(2)}</strong>
          </p>
        </div>
        <button
          onClick={toggleOnline}
          className={`rounded-xl px-5 py-2.5 text-sm font-semibold text-white ${
            profile?.online ? 'bg-emerald-600' : 'bg-slate-700'
          }`}
        >
          {profile?.online ? 'Online (Go Offline)' : 'Offline (Go Online)'}
        </button>
      </div>

      {error && <div className="rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</div>}

      <div className="grid gap-6 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-4 text-lg font-bold text-slate-900">Active Delivery</h2>
          {ordersData.activeOrders.length === 0 ? (
            <p className="text-sm text-slate-500">No active delivery assigned.</p>
          ) : (
            ordersData.activeOrders.map((o) => (
              <div key={o.id} className="space-y-3 rounded-xl border border-slate-100 p-4">
                <div className="flex justify-between">
                  <span className="font-bold">Order #{o.id} · {o.restaurantName}</span>
                  <StatusBadge status={o.status} />
                </div>
                <p className="text-xs text-slate-600">
                  Deliver to: {o.deliveryName} ({o.deliveryPhone}) — {o.deliveryLine1}, {o.deliveryCity}
                </p>
                {o.status === 'READY_FOR_PICKUP' && (
                  <button
                    onClick={() => pickupOrder(o.id)}
                    className="w-full rounded-xl bg-brand-500 py-2 text-sm font-semibold text-white"
                  >
                    Mark Picked Up
                  </button>
                )}
                {o.status === 'PICKED_UP' && (
                  <div className="flex gap-2">
                    <input
                      type="text"
                      maxLength={4}
                      placeholder="4-digit customer code"
                      value={codeInputs[o.id] || ''}
                      onChange={(e) => setCodeInputs({ ...codeInputs, [o.id]: e.target.value })}
                      className="flex-1 rounded-xl border border-slate-300 px-3 py-2 text-sm"
                    />
                    <button
                      onClick={() => deliverOrder(o.id)}
                      className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white"
                    >
                      Confirm Delivery
                    </button>
                  </div>
                )}
              </div>
            ))
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-4 text-lg font-bold text-slate-900">Ready for Pickup</h2>
          {ordersData.availableOrders.length === 0 ? (
            <p className="text-sm text-slate-500">
              {profile?.online ? 'No unassigned ready orders right now.' : 'Go online to see available orders.'}
            </p>
          ) : (
            <div className="space-y-3">
              {ordersData.availableOrders.map((o) => (
                <div key={o.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-4">
                  <div>
                    <p className="font-semibold">Order #{o.id} · {o.restaurantName}</p>
                    <p className="text-xs text-slate-500">{o.deliveryLine1}, {o.deliveryCity}</p>
                  </div>
                  <button
                    onClick={() => acceptOrder(o.id)}
                    className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-semibold text-white"
                  >
                    Accept
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
