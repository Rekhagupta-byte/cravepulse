import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Trash2, Plus, Minus, MapPin } from 'lucide-react'
import api, { getApiError } from '../api/client'

export default function CartCheckoutPage() {
  const navigate = useNavigate()
  const [cart, setCart] = useState(null)
  const [config, setConfig] = useState(null)
  const [addresses, setAddresses] = useState([])
  const [selectedAddressId, setSelectedAddressId] = useState(null)
  const [paymentMethod, setPaymentMethod] = useState('COD')
  const [loading, setLoading] = useState(true)
  const [placing, setPlacing] = useState(false)
  const [error, setError] = useState('')
  const [showAddrForm, setShowAddrForm] = useState(false)
  const [newAddr, setNewAddr] = useState({
    label: 'Home',
    line1: '',
    line2: '',
    city: '',
    state: 'Karnataka',
    postalCode: '',
    isDefault: true,
  })

  const loadAll = async () => {
    setLoading(true)
    setError('')
    try {
      const [cartRes, addrRes, configRes] = await Promise.all([api.get('/cart'), api.get('/addresses'), api.get('/config/public')])
      setConfig(configRes.data.data)
      setCart(cartRes.data.data)
      const list = addrRes.data.data
      setAddresses(list)
      const def = list.find((a) => a.default) || list[0]
      if (def) setSelectedAddressId(def.id)
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadAll()
  }, [])

  const updateQty = async (itemId, quantity) => {
    if (quantity < 1) {
      const res = await api.delete(`/cart/items/${itemId}`)
      setCart(res.data.data)
    } else {
      const res = await api.put(`/cart/items/${itemId}`, { quantity })
      setCart(res.data.data)
    }
  }

  const addAddress = async (e) => {
    e.preventDefault()
    setError('')
    try {
      const res = await api.post('/addresses', newAddr)
      const saved = res.data.data
      setAddresses((prev) => [saved, ...prev])
      setSelectedAddressId(saved.id)
      setShowAddrForm(false)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const setDefaultAddress = async (id) => {
    try {
      await api.patch(`/addresses/${id}/default`)
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const deleteAddress = async (id) => {
    try {
      await api.delete(`/addresses/${id}`)
      loadAll()
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const placeOrder = async () => {
    if (!selectedAddressId) {
      setError('Please select or add a delivery address.')
      return
    }
    setPlacing(true)
    setError('')
    try {
      const idempotencyKey = crypto.randomUUID()
      const res = await api.post('/orders', {
        addressId: selectedAddressId,
        paymentMethod,
        idempotencyKey,
      })
      const order = res.data.data

      if (paymentMethod === 'RAZORPAY' && order.payment && !order.payment.testFallbackMode && window.Razorpay) {
        const rzp = new window.Razorpay({
          key: order.payment.razorpayKeyId,
          amount: Math.round(Number(order.payment.amount) * 100),
          currency: config?.currency,
          name: config?.brandName,
          order_id: order.payment.razorpayOrderId,
          handler: async (resp) => {
            await api.post('/payments/verify', {
              orderId: order.id,
              razorpayOrderId: resp.razorpay_order_id,
              razorpayPaymentId: resp.razorpay_payment_id,
              razorpaySignature: resp.razorpay_signature,
            })
            navigate(`/orders/${order.id}`)
          },
          modal: {
            ondismiss: () => navigate(`/orders/${order.id}`),
          },
        })
        rzp.open()
        return
      }

      navigate(`/orders/${order.id}`)
    } catch (err) {
      setError(getApiError(err, 'Checkout failed'))
    } finally {
      setPlacing(false)
    }
  }

  if (loading) return <div className="mx-auto max-w-4xl px-4 py-12 text-slate-500">Loading cart...</div>

  if (!cart || cart.items.length === 0) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12 text-center">
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12">
          <h1 className="text-xl font-bold text-slate-800">Your cart is empty</h1>
          <p className="mt-1 text-sm text-slate-500">Explore restaurants to add delicious items.</p>
          <button
            onClick={() => navigate('/')}
            className="mt-4 rounded-xl bg-brand-500 px-5 py-2.5 text-sm font-semibold text-white"
          >
            Browse Restaurants
          </button>
        </div>
      </div>
    )
  }

  const subtotal = Number(cart.subtotal)
  const deliveryFee = Number(config?.deliveryFee ?? 0)
  const taxRate = Number(config?.taxRate ?? 0)
  const tax = +(subtotal * taxRate).toFixed(2)
  const total = +(subtotal + deliveryFee + tax).toFixed(2)

  return (
    <div className="mx-auto max-w-5xl px-4 py-8">
      <h1 className="mb-6 text-2xl font-bold text-slate-900">Checkout — {cart.restaurantName}</h1>
      {error && <div className="mb-4 rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</div>}

      <div className="grid gap-8 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="mb-4 font-bold text-slate-800">Items</h2>
            <div className="divide-y divide-slate-100">
              {cart.items.map((item) => (
                <div key={item.id} className="flex items-center justify-between py-3">
                  <div>
                    <p className="font-medium text-slate-900">{item.name}</p>
                    <p className="text-xs text-slate-500">₹{Number(item.unitPrice).toFixed(2)} each</p>
                  </div>
                  <div className="flex items-center gap-3">
                    <div className="flex items-center rounded-lg border border-slate-200">
                      <button onClick={() => updateQty(item.id, item.quantity - 1)} className="p-1.5">
                        <Minus className="h-3.5 w-3.5" />
                      </button>
                      <span className="px-2.5 text-sm font-semibold">{item.quantity}</span>
                      <button onClick={() => updateQty(item.id, item.quantity + 1)} className="p-1.5">
                        <Plus className="h-3.5 w-3.5" />
                      </button>
                    </div>
                    <span className="w-20 text-right font-semibold">₹{Number(item.lineTotal).toFixed(2)}</span>
                    <button onClick={() => updateQty(item.id, 0)} className="text-slate-400 hover:text-rose-500">
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="font-bold text-slate-800">Delivery Address</h2>
              <button
                onClick={() => setShowAddrForm((v) => !v)}
                className="text-xs font-semibold text-brand-600 hover:underline"
              >
                {showAddrForm ? 'Cancel' : '+ Add Address'}
              </button>
            </div>

            {showAddrForm && (
              <form onSubmit={addAddress} className="mb-4 grid gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-2">
                <input
                  required
                  placeholder="Label (Home/Work)"
                  value={newAddr.label}
                  onChange={(e) => setNewAddr({ ...newAddr, label: e.target.value })}
                  className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <input
                  required
                  placeholder="Address Line 1"
                  value={newAddr.line1}
                  onChange={(e) => setNewAddr({ ...newAddr, line1: e.target.value })}
                  className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <input
                  required
                  placeholder="City"
                  value={newAddr.city}
                  onChange={(e) => setNewAddr({ ...newAddr, city: e.target.value })}
                  className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <input
                  required
                  placeholder="State"
                  value={newAddr.state}
                  onChange={(e) => setNewAddr({ ...newAddr, state: e.target.value })}
                  className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <input
                  required
                  placeholder="Postal Code"
                  value={newAddr.postalCode}
                  onChange={(e) => setNewAddr({ ...newAddr, postalCode: e.target.value })}
                  className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <button className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white">
                  Save Address
                </button>
              </form>
            )}

            <div className="grid gap-3 sm:grid-cols-2">
              {addresses.map((addr) => (
                <label
                  key={addr.id}
                  className={`cursor-pointer rounded-xl border p-3 text-sm ${
                    selectedAddressId === addr.id
                      ? 'border-brand-500 bg-brand-50/50'
                      : 'border-slate-200 hover:border-slate-300'
                  }`}
                >
                  <div className="flex items-center gap-2 font-semibold">
                    <input
                      type="radio"
                      name="address"
                      checked={selectedAddressId === addr.id}
                      onChange={() => setSelectedAddressId(addr.id)}
                    />
                    <MapPin className="h-3.5 w-3.5 text-brand-500" />
                    <span>{addr.label}</span>
                  </div>
                  <p className="mt-1 text-xs text-slate-600">
                    {addr.line1}, {addr.city} - {addr.postalCode}
                  </p>
                  <div className="mt-2 flex gap-3 text-xs">
                    {!addr.default && (
                      <button
                        type="button"
                        onClick={() => setDefaultAddress(addr.id)}
                        className="text-brand-600 hover:underline"
                      >
                        Set default
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => deleteAddress(addr.id)}
                      className="text-rose-600 hover:underline"
                    >
                      Delete
                    </button>
                  </div>
                </label>
              ))}
            </div>
          </div>
        </div>

        <div className="h-fit rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-4 font-bold text-slate-800">Order Summary</h2>
          <div className="space-y-2 text-sm text-slate-600">
            <div className="flex justify-between">
              <span>Item Subtotal (est.)</span>
              <span>₹{subtotal.toFixed(2)}</span>
            </div>
            <div className="flex justify-between">
              <span>Delivery Fee</span>
              <span>₹{deliveryFee.toFixed(2)}</span>
            </div>
            <div className="flex justify-between">
              <span>Tax ({(taxRate * 100).toFixed(2)}%)</span>
              <span>₹{tax.toFixed(2)}</span>
            </div>
            <div className="flex justify-between border-t border-slate-200 pt-2 text-base font-bold text-slate-900">
              <span>Total</span>
              <span>₹{total.toFixed(2)}</span>
            </div>
          </div>

          <div className="mt-5 space-y-2">
            <label className="block text-xs font-semibold uppercase text-slate-500">Payment Method</label>
            <select
              value={paymentMethod}
              onChange={(e) => setPaymentMethod(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="COD">Cash on Delivery</option>
              <option value="RAZORPAY">Online (Razorpay Test Mode)</option>
            </select>
          </div>

          <button
            disabled={placing}
            onClick={placeOrder}
            className="mt-5 w-full rounded-xl bg-brand-500 py-3 text-sm font-semibold text-white hover:bg-brand-600 disabled:opacity-50"
          >
            {placing ? 'Placing Order...' : 'Place Order'}
          </button>
        </div>
      </div>
    </div>
  )
}



