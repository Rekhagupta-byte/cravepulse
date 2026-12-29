import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api, { getApiError } from '../api/client'
import StatusBadge from '../components/StatusBadge'

export default function OrdersPage() {
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    api
      .get('/orders')
      .then((res) => setOrders(res.data.data.content))
      .catch((err) => setError(getApiError(err)))
      .finally(() => setLoading(false))
  }, [])

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <h1 className="mb-6 text-2xl font-bold text-slate-900">My Orders</h1>
      {error && <div className="mb-4 rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</div>}

      {loading ? (
        <div className="text-slate-500">Loading orders...</div>
      ) : orders.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-slate-500">
          You haven&apos;t placed any orders yet.
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map((o) => (
            <Link
              key={o.id}
              to={`/orders/${o.id}`}
              className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm hover:border-brand-300"
            >
              <div>
                <p className="text-xs text-slate-400">Order #{o.id}</p>
                <h2 className="font-bold text-slate-900">{o.restaurantName}</h2>
                <p className="text-xs text-slate-500">
                  {new Date(o.createdAt).toLocaleString()} · {o.paymentMethod}
                </p>
              </div>
              <div className="flex items-center gap-4">
                <StatusBadge status={o.status} />
                <span className="font-bold text-slate-900">₹{Number(o.totalAmount).toFixed(2)}</span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
