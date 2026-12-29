import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { Plus, Star, MapPin, ShoppingBag } from 'lucide-react'
import api, { getApiError } from '../api/client'
import { useAuth } from '../context/AuthContext'

export default function RestaurantMenuPage() {
  const { id } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()

  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [feedback, setFeedback] = useState('')
  const [conflictModal, setConflictModal] = useState(null)

  useEffect(() => {
    setLoading(true)
    api
      .get(`/restaurants/${id}/menu`)
      .then((res) => setData(res.data.data))
      .catch((err) => setError(getApiError(err, 'Failed to load menu')))
      .finally(() => setLoading(false))
  }, [id])

  const addToCart = async (menuItemId, clearExisting = false) => {
    if (!user) {
      navigate('/login')
      return
    }
    if (user.role !== 'CUSTOMER') {
      setFeedback('Switch to a customer account to place orders.')
      return
    }
    setFeedback('')
    try {
      await api.post('/cart/items', { menuItemId, quantity: 1, clearExisting })
      setConflictModal(null)
      setFeedback('Added to cart!')
    } catch (err) {
      if (err?.response?.data?.code === 'CART_RESTAURANT_MISMATCH') {
        setConflictModal({ menuItemId, message: err.response.data.message })
      } else {
        setFeedback(getApiError(err, 'Could not add item'))
      }
    }
  }

  if (loading) {
    return <div className="mx-auto max-w-4xl px-4 py-12 text-center text-slate-500">Loading menu...</div>
  }
  if (error || !data) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12">
        <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-rose-700">{error || 'Not found'}</div>
      </div>
    )
  }

  const { restaurant, categories, items } = data

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <div className="mb-8 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">{restaurant.name}</h1>
            <p className="mt-1 text-sm text-slate-600">{restaurant.description}</p>
            <div className="mt-3 flex flex-wrap items-center gap-4 text-xs text-slate-500">
              <span className="font-semibold text-brand-600">{restaurant.cuisine}</span>
              <span className="inline-flex items-center gap-1">
                <MapPin className="h-3.5 w-3.5" />
                {restaurant.addressLine}, {restaurant.city}
              </span>
              <span className="inline-flex items-center gap-1 font-semibold text-emerald-700">
                <Star className="h-3.5 w-3.5 fill-emerald-500 text-emerald-500" />
                {Number(restaurant.averageRating || 0).toFixed(1)} ({restaurant.totalRatings})
              </span>
            </div>
          </div>
          {user?.role === 'CUSTOMER' && (
            <button
              onClick={() => navigate('/cart')}
              className="inline-flex items-center gap-2 rounded-xl bg-brand-500 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-600"
            >
              <ShoppingBag className="h-4 w-4" />
              View Cart
            </button>
          )}
        </div>
      </div>

      {feedback && (
        <div className="mb-6 rounded-xl border border-brand-200 bg-brand-50 px-4 py-3 text-sm text-brand-800">
          {feedback}
        </div>
      )}

      {categories.map((cat) => {
        const catItems = items.filter((i) => i.categoryId === cat.id)
        if (catItems.length === 0) return null
        return (
          <section key={cat.id} className="mb-8">
            <h2 className="mb-4 text-lg font-bold text-slate-800">{cat.name}</h2>
            <div className="grid gap-4 sm:grid-cols-2">
              {catItems.map((item) => (
                <div
                  key={item.id}
                  className="flex justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm"
                >
                  <div className="flex-1">
                    <div className="flex items-center gap-2">
                      <span
                        className={`inline-block h-3 w-3 rounded-sm border ${
                          item.veg ? 'border-emerald-600 bg-emerald-500' : 'border-rose-600 bg-rose-500'
                        }`}
                        title={item.veg ? 'Veg' : 'Non-Veg'}
                      />
                      <h3 className="font-semibold text-slate-900">{item.name}</h3>
                    </div>
                    <p className="mt-1 text-xs text-slate-500">{item.description}</p>
                    <p className="mt-2 font-bold text-slate-900">₹{Number(item.price).toFixed(2)}</p>
                  </div>

                  <div className="flex flex-col items-end justify-between gap-2">
                    {item.imagePath && (
                      <img
                        src={item.imagePath}
                        alt={item.name}
                        className="h-16 w-16 rounded-xl object-cover"
                      />
                    )}
                    <button
                      disabled={!item.available || !restaurant.open}
                      onClick={() => addToCart(item.id)}
                      className="inline-flex items-center gap-1 rounded-xl border border-brand-500 px-3 py-1.5 text-xs font-semibold text-brand-600 hover:bg-brand-50 disabled:cursor-not-allowed disabled:opacity-40"
                    >
                      <Plus className="h-3.5 w-3.5" />
                      {item.available ? 'Add' : 'Sold Out'}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </section>
        )
      })}

      {conflictModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Replace Cart?</h3>
            <p className="mt-2 text-sm text-slate-600">{conflictModal.message}</p>
            <div className="mt-5 flex justify-end gap-3">
              <button
                onClick={() => setConflictModal(null)}
                className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
              >
                Keep Current
              </button>
              <button
                onClick={() => addToCart(conflictModal.menuItemId, true)}
                className="rounded-xl bg-brand-500 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-600"
              >
                Clear & Add
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
