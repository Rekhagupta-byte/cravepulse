import { useEffect, useState } from 'react'
import api, { getApiError } from '../api/client'
import StatusBadge from '../components/StatusBadge'

export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null)
  const [restaurants, setRestaurants] = useState([])
  const [partners, setPartners] = useState([])
  const [users, setUsers] = useState([])
  const [orders, setOrders] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const loadAll = async () => {
    setError('')
    try {
      const [sRes, rRes, pRes, uRes, oRes] = await Promise.all([
        api.get('/admin/dashboard'),
        api.get('/admin/restaurants'),
        api.get('/admin/delivery-partners'),
        api.get('/admin/users'),
        api.get('/admin/orders'),
      ])
      setStats(sRes.data.data)
      setRestaurants(rRes.data.data.content)
      setPartners(pRes.data.data.content)
      setUsers(uRes.data.data.content)
      setOrders(oRes.data.data.content)
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadAll()
  }, [])

  const approveRestaurant = async (id, status) => {
    try {
      await api.patch(`/admin/restaurants/${id}/approval`, { status })
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const approvePartner = async (id, status) => {
    try {
      await api.patch(`/admin/delivery-partners/${id}/approval`, { status })
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const toggleUserActive = async (id, active) => {
    try {
      await api.patch(`/admin/users/${id}/status`, { active })
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  if (loading) return <div className="mx-auto max-w-6xl px-4 py-12 text-slate-500">Loading admin console...</div>

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 space-y-8">
      <h1 className="text-2xl font-bold text-slate-900">Admin Console</h1>
      {error && <div className="rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</div>}

      {stats && (
        <div className="grid gap-4 sm:grid-cols-3 lg:grid-cols-6">
          {[
            ['Users', stats.totalUsers],
            ['Restaurants', stats.totalRestaurants],
            ['Pending Kitchens', stats.pendingRestaurants],
            ['Pending Riders', stats.pendingDeliveryPartners],
            ['Orders', stats.totalOrders],
            ['Revenue', `₹${Number(stats.deliveredRevenue || 0).toFixed(2)}`],
          ].map(([label, val]) => (
            <div key={label} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
              <p className="text-xs text-slate-500">{label}</p>
              <p className="mt-1 text-xl font-bold text-slate-900">{val}</p>
            </div>
          ))}
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-4 font-bold text-slate-900">Restaurants</h2>
          <div className="space-y-3">
            {restaurants.map((r) => (
              <div key={r.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3 text-sm">
                <div>
                  <p className="font-semibold">{r.name}</p>
                  <p className="text-xs text-slate-500">{r.city} · {r.cuisine}</p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={r.approvalStatus} />
                  {r.approvalStatus !== 'APPROVED' && (
                    <button onClick={() => approveRestaurant(r.id, 'APPROVED')} className="rounded-lg bg-emerald-600 px-2.5 py-1 text-xs font-semibold text-white">Approve</button>
                  )}
                  {r.approvalStatus !== 'REJECTED' && (
                    <button onClick={() => approveRestaurant(r.id, 'REJECTED')} className="rounded-lg bg-rose-600 px-2.5 py-1 text-xs font-semibold text-white">Reject</button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-4 font-bold text-slate-900">Delivery Partners</h2>
          <div className="space-y-3">
            {partners.map((p) => (
              <div key={p.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3 text-sm">
                <div>
                  <p className="font-semibold">{p.name}</p>
                  <p className="text-xs text-slate-500">{p.vehicleType} · {p.phone}</p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={p.approvalStatus} />
                  {p.approvalStatus !== 'APPROVED' && (
                    <button onClick={() => approvePartner(p.id, 'APPROVED')} className="rounded-lg bg-emerald-600 px-2.5 py-1 text-xs font-semibold text-white">Approve</button>
                  )}
                  {p.approvalStatus !== 'REJECTED' && (
                    <button onClick={() => approvePartner(p.id, 'REJECTED')} className="rounded-lg bg-rose-600 px-2.5 py-1 text-xs font-semibold text-white">Reject</button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 className="mb-4 font-bold text-slate-900">Recent Platform Orders</h2>
        {orders.length === 0 ? (
          <p className="text-sm text-slate-500">No orders placed yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="py-2 pr-4">Order</th>
                  <th className="py-2 pr-4">Restaurant</th>
                  <th className="py-2 pr-4">Customer</th>
                  <th className="py-2 pr-4">Total</th>
                  <th className="py-2 pr-4">Payment</th>
                  <th className="py-2">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {orders.map((o) => (
                  <tr key={o.id}>
                    <td className="py-2.5 pr-4 font-semibold">#{o.id}</td>
                    <td className="py-2.5 pr-4">{o.restaurantName}</td>
                    <td className="py-2.5 pr-4">{o.deliveryName}</td>
                    <td className="py-2.5 pr-4 font-medium">₹{Number(o.totalAmount).toFixed(2)}</td>
                    <td className="py-2.5 pr-4 text-xs">{o.paymentMethod}</td>
                    <td className="py-2.5"><StatusBadge status={o.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 className="mb-4 font-bold text-slate-900">Users</h2>
        <div className="grid gap-3 sm:grid-cols-2">
          {users.map((u) => (
            <div key={u.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3 text-sm">
              <div>
                <p className="font-semibold">{u.name} <span className="text-xs text-slate-400">({u.role})</span></p>
                <p className="text-xs text-slate-500">{u.email}</p>
              </div>
              <button
                onClick={() => toggleUserActive(u.id, !u.active)}
                className={`rounded-lg px-3 py-1 text-xs font-semibold ${
                  u.active ? 'bg-rose-100 text-rose-700' : 'bg-emerald-100 text-emerald-700'
                }`}
              >
                {u.active ? 'Block' : 'Unblock'}
              </button>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}
