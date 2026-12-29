import { useCallback, useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import api, { getApiError } from '../api/client'
import StatusBadge from '../components/StatusBadge'
import { useOrderSocket } from '../hooks/useOrderSocket'

export default function OrderTrackingPage() {
  const { id } = useParams()
  const [order, setOrder] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [rating, setRating] = useState(5)
  const [comment, setComment] = useState('')
  const [actionMsg, setActionMsg] = useState('')

  const fetchOrder = useCallback(async () => {
    try {
      const res = await api.get(`/orders/${id}`)
      setOrder(res.data.data)
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }, [id])

  useEffect(() => {
    fetchOrder()
  }, [fetchOrder])

  useOrderSocket({
    topic: `/topic/orders/${id}`,
    enabled: Boolean(id),
    onMessage: () => fetchOrder(),
    onReconnect: () => fetchOrder(),
  })

  const handleCancel = async () => {
    setActionMsg('')
    try {
      await api.post(`/orders/${id}/cancel`, { reason: 'Cancelled by customer' })
      fetchOrder()
    } catch (err) {
      setActionMsg(getApiError(err))
    }
  }

  const handleCompletePayment = async () => {
    setActionMsg('')
    try {
      if (order.payment?.testFallbackMode) {
        await api.post(`/payments/test-simulate/${id}`)
        setActionMsg('Test payment confirmed! Order is now placed.')
        fetchOrder()
        return
      }
      const payData = order.payment || (await api.post(`/payments/retry/${id}`)).data.data
      if (window.Razorpay) {
        const rzp = new window.Razorpay({
          key: payData.razorpayKeyId,
          amount: Math.round(Number(payData.amount) * 100),
          currency: 'INR',
          name: 'CravePulse',
          order_id: payData.razorpayOrderId,
          handler: async (resp) => {
            await api.post('/payments/verify', {
              orderId: order.id,
              razorpayOrderId: resp.razorpay_order_id,
              razorpayPaymentId: resp.razorpay_payment_id,
              razorpaySignature: resp.razorpay_signature,
            })
            fetchOrder()
          },
        })
        rzp.open()
      }
    } catch (err) {
      setActionMsg(getApiError(err))
    }
  }

  const handleReview = async (e) => {
    e.preventDefault()
    setActionMsg('')
    try {
      await api.post(`/orders/${id}/review`, { rating, comment })
      setActionMsg('Thank you for your review!')
      fetchOrder()
    } catch (err) {
      setActionMsg(getApiError(err))
    }
  }

  if (loading) return <div className="mx-auto max-w-4xl px-4 py-12 text-slate-500">Loading order...</div>
  if (error || !order) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12">
        <div className="rounded-xl bg-rose-50 p-4 text-rose-700">{error || 'Order not found'}</div>
      </div>
    )
  }

  const canCancel = order.status === 'PAYMENT_PENDING' || order.status === 'PLACED'

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div>
          <p className="text-xs text-slate-400">Order #{order.id}</p>
          <h1 className="text-2xl font-bold text-slate-900">{order.restaurantName}</h1>
          <p className="mt-1 text-sm text-slate-600">
            Deliver to: {order.deliveryLine1}, {order.deliveryCity}
          </p>
        </div>
        <div className="text-right">
          <StatusBadge status={order.status} />
          <p className="mt-2 text-lg font-bold text-slate-900">₹{Number(order.totalAmount).toFixed(2)}</p>
        </div>
      </div>

      {actionMsg && (
        <div className="mb-6 rounded-xl border border-brand-200 bg-brand-50 p-3 text-sm text-brand-800">
          {actionMsg}
        </div>
      )}

      {order.deliveryCode && order.status !== 'DELIVERED' && order.status !== 'CANCELLED' && (
        <div className="mb-6 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
          Your 4-digit delivery confirmation code:{' '}
          <span className="font-mono text-lg font-bold">{order.deliveryCode}</span>. Share this only with the
          delivery partner at handoff.
        </div>
      )}

      <div className="grid gap-6 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-3 font-bold text-slate-800">Items</h2>
          <div className="space-y-2 text-sm">
            {order.items.map((item) => (
              <div key={item.id} className="flex justify-between">
                <span>
                  {item.quantity}x {item.itemName}
                </span>
                <span className="font-medium">₹{Number(item.lineTotal).toFixed(2)}</span>
              </div>
            ))}
          </div>
          {order.status === 'PAYMENT_PENDING' && (
            <button
              onClick={handleCompletePayment}
              className="mt-5 w-full rounded-xl bg-brand-500 py-2 text-sm font-semibold text-white hover:bg-brand-600"
            >
              {order.payment?.testFallbackMode ? 'Complete Test Payment' : 'Pay Now'}
            </button>
          )}
          {canCancel && (
            <button
              onClick={handleCancel}
              className="mt-3 w-full rounded-xl border border-rose-300 py-2 text-sm font-semibold text-rose-600 hover:bg-rose-50"
            >
              Cancel Order
            </button>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-3 font-bold text-slate-800">Live Status Timeline</h2>
          <ol className="space-y-3 border-l-2 border-brand-200 pl-4 text-sm">
            {order.history.map((h, idx) => (
              <li key={idx}>
                <p className="font-semibold text-slate-900">{h.toStatus.replaceAll('_', ' ')}</p>
                <p className="text-xs text-slate-500">
                  {new Date(h.createdAt).toLocaleString()} {h.note ? `· ${h.note}` : ''}
                </p>
              </li>
            ))}
          </ol>
        </div>
      </div>

      {order.status === 'DELIVERED' && !order.reviewed && (
        <form onSubmit={handleReview} className="mt-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="font-bold text-slate-800">Rate Your Order</h2>
          <div className="mt-3 flex flex-wrap gap-3">
            <select
              value={rating}
              onChange={(e) => setRating(Number(e.target.value))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
            >
              {[5, 4, 3, 2, 1].map((n) => (
                <option key={n} value={n}>
                  {n} Star{n > 1 ? 's' : ''}
                </option>
              ))}
            </select>
            <input
              type="text"
              placeholder="Share your feedback..."
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              className="flex-1 rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <button className="rounded-xl bg-brand-500 px-5 py-2 text-sm font-semibold text-white">
              Submit Review
            </button>
          </div>
        </form>
      )}
    </div>
  )
}
