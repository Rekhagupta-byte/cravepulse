import { useCallback, useEffect, useState } from 'react'
import { Trash2, Upload, Pencil } from 'lucide-react'
import api, { getApiError } from '../api/client'
import StatusBadge from '../components/StatusBadge'
import { useOrderSocket } from '../hooks/useOrderSocket'

export default function OwnerDashboardPage() {
  const [restaurants, setRestaurants] = useState([])
  const [selectedId, setSelectedId] = useState(null)
  const [menuData, setMenuData] = useState(null)
  const [orders, setOrders] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [analytics, setAnalytics] = useState({ deliveredOrders: 0, totalRevenue: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [msg, setMsg] = useState('')

  const [newRest, setNewRest] = useState({ name: '', city: '', cuisine: '', addressLine: '', description: '' })
  const [editingProfile, setEditingProfile] = useState(false)
  const [profileForm, setProfileForm] = useState({ name: '', city: '', cuisine: '', addressLine: '', description: '' })
  const [newCat, setNewCat] = useState('')
  const [newItem, setNewItem] = useState({ categoryId: '', name: '', description: '', price: '', veg: true })
  const [editingItem, setEditingItem] = useState(null)

  const loadOwnerData = useCallback(async (restId = selectedId, filter = statusFilter) => {
    setError('')
    try {
      const [restRes, ordRes, anaRes] = await Promise.all([
        api.get('/owner/restaurants'),
        api.get('/owner/orders', { params: filter ? { status: filter } : {} }),
        api.get('/owner/analytics'),
      ])
      const list = restRes.data.data
      setRestaurants(list)
      setOrders(ordRes.data.data.content)
      setAnalytics(anaRes.data.data)

      const activeId = restId || list[0]?.id
      if (activeId) {
        setSelectedId(activeId)
        const menuRes = await api.get('/owner/restaurant', { params: { restaurantId: activeId } })
        setMenuData(menuRes.data.data)
        const r = menuRes.data.data.restaurant
        setProfileForm({
          name: r.name || '',
          city: r.city || '',
          cuisine: r.cuisine || '',
          addressLine: r.addressLine || '',
          description: r.description || '',
        })
      }
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }, [selectedId, statusFilter])

  useEffect(() => {
    loadOwnerData()
  }, [])

  useOrderSocket({
    topic: selectedId ? `/topic/restaurants/${selectedId}/orders` : null,
    enabled: Boolean(selectedId),
    onMessage: () => loadOwnerData(selectedId, statusFilter),
    onReconnect: () => loadOwnerData(selectedId, statusFilter),
  })

  const createRestaurant = async (e) => {
    e.preventDefault()
    setError('')
    try {
      const res = await api.post('/owner/restaurant', newRest)
      setNewRest({ name: '', city: '', cuisine: '', addressLine: '', description: '' })
      loadOwnerData(res.data.data.id, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const saveProfile = async (e) => {
    e.preventDefault()
    setError('')
    try {
      await api.put(`/owner/restaurant?restaurantId=${selectedId}`, profileForm)
      setEditingProfile(false)
      setMsg('Restaurant profile updated')
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const toggleOpen = async () => {
    try {
      await api.patch(`/owner/restaurant/open?restaurantId=${selectedId}`, { open: !menuData.restaurant.open })
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const updateOrderStatus = async (orderId, status) => {
    try {
      await api.patch(`/owner/orders/${orderId}/status`, { status })
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const createCategory = async (e) => {
    e.preventDefault()
    try {
      await api.post('/owner/categories', { restaurantId: selectedId, name: newCat, sortOrder: 1 })
      setNewCat('')
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const deleteCategory = async (catId) => {
    try {
      await api.delete(`/owner/categories/${catId}`)
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const createMenuItem = async (e) => {
    e.preventDefault()
    try {
      await api.post('/owner/menu-items', {
        restaurantId: selectedId,
        categoryId: Number(newItem.categoryId || menuData.categories[0]?.id),
        name: newItem.name,
        description: newItem.description,
        price: Number(newItem.price),
        veg: newItem.veg,
        available: true,
      })
      setNewItem({ categoryId: '', name: '', description: '', price: '', veg: true })
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const saveEditedItem = async (e) => {
    e.preventDefault()
    try {
      await api.put(`/owner/menu-items/${editingItem.id}`, {
        categoryId: Number(editingItem.categoryId),
        name: editingItem.name,
        description: editingItem.description,
        price: Number(editingItem.price),
        veg: editingItem.veg,
        available: editingItem.available,
      })
      setEditingItem(null)
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const deleteMenuItem = async (itemId) => {
    try {
      await api.delete(`/owner/menu-items/${itemId}`)
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const uploadItemImage = async (itemId, file) => {
    if (!file) return
    const formData = new FormData()
    formData.append('file', file)
    try {
      await api.post(`/owner/menu-items/${itemId}/image`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      setMsg('Menu item image uploaded')
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  const toggleItemAvailability = async (item) => {
    try {
      await api.put(`/owner/menu-items/${item.id}`, {
        categoryId: item.categoryId,
        name: item.name,
        description: item.description,
        price: item.price,
        veg: item.veg,
        available: !item.available,
      })
      loadOwnerData(selectedId, statusFilter)
    } catch (err) {
      setError(getApiError(err))
    }
  }

  if (loading) return <div className="mx-auto max-w-6xl px-4 py-12 text-slate-500">Loading dashboard...</div>

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Restaurant Owner Dashboard</h1>
          <p className="text-sm text-slate-500">
            Delivered Orders: <strong>{analytics.deliveredOrders}</strong> · Total Revenue:{' '}
            <strong>₹{Number(analytics.totalRevenue || 0).toFixed(2)}</strong>
          </p>
        </div>

        {restaurants.length > 0 && (
          <div className="flex flex-wrap items-center gap-3">
            <select
              value={selectedId || ''}
              onChange={(e) => {
                const id = Number(e.target.value)
                setSelectedId(id)
                loadOwnerData(id, statusFilter)
              }}
              className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              {restaurants.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.name} ({r.approvalStatus})
                </option>
              ))}
            </select>
            <button
              onClick={() => setEditingProfile((v) => !v)}
              className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700"
            >
              {editingProfile ? 'Close Profile' : 'Edit Profile'}
            </button>
            {menuData && (
              <button
                onClick={toggleOpen}
                className={`rounded-xl px-4 py-2 text-sm font-semibold text-white ${
                  menuData.restaurant.open ? 'bg-emerald-600' : 'bg-slate-700'
                }`}
              >
                {menuData.restaurant.open ? 'Open (Click to Close)' : 'Closed (Click to Open)'}
              </button>
            )}
          </div>
        )}
      </div>

      {error && <div className="rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</div>}
      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-700">{msg}</div>}

      {editingProfile && (
        <form onSubmit={saveProfile} className="grid gap-3 rounded-2xl border border-slate-200 bg-white p-5 sm:grid-cols-2">
          <h2 className="sm:col-span-2 font-bold text-slate-900">Edit Restaurant Profile</h2>
          <input required placeholder="Name" value={profileForm.name} onChange={(e) => setProfileForm({ ...profileForm, name: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input required placeholder="City" value={profileForm.city} onChange={(e) => setProfileForm({ ...profileForm, city: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input required placeholder="Cuisine" value={profileForm.cuisine} onChange={(e) => setProfileForm({ ...profileForm, cuisine: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input required placeholder="Address" value={profileForm.addressLine} onChange={(e) => setProfileForm({ ...profileForm, addressLine: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input placeholder="Description" value={profileForm.description} onChange={(e) => setProfileForm({ ...profileForm, description: e.target.value })} className="sm:col-span-2 rounded-xl border px-3 py-2 text-sm" />
          <button className="rounded-xl bg-brand-500 py-2 text-sm font-semibold text-white">Save Profile</button>
        </form>
      )}

      {restaurants.length === 0 ? (
        <form onSubmit={createRestaurant} className="grid gap-3 rounded-2xl border border-slate-200 bg-white p-6 sm:grid-cols-2">
          <h2 className="sm:col-span-2 text-lg font-bold">Register Your Restaurant</h2>
          <input required placeholder="Name" value={newRest.name} onChange={(e) => setNewRest({ ...newRest, name: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input required placeholder="City" value={newRest.city} onChange={(e) => setNewRest({ ...newRest, city: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input required placeholder="Cuisine" value={newRest.cuisine} onChange={(e) => setNewRest({ ...newRest, cuisine: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input required placeholder="Address" value={newRest.addressLine} onChange={(e) => setNewRest({ ...newRest, addressLine: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
          <input placeholder="Description" value={newRest.description} onChange={(e) => setNewRest({ ...newRest, description: e.target.value })} className="sm:col-span-2 rounded-xl border px-3 py-2 text-sm" />
          <button className="rounded-xl bg-brand-500 py-2 text-sm font-semibold text-white">Submit for Approval</button>
        </form>
      ) : (
        <div className="grid gap-8 lg:grid-cols-2">
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="mb-4 flex items-center justify-between gap-2">
              <h2 className="text-lg font-bold text-slate-900">Orders</h2>
              <select
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value)
                  loadOwnerData(selectedId, e.target.value)
                }}
                className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs"
              >
                <option value="">All Statuses</option>
                {['PLACED', 'ACCEPTED', 'PREPARING', 'READY_FOR_PICKUP', 'PICKED_UP', 'DELIVERED', 'CANCELLED', 'REJECTED'].map((s) => (
                  <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
                ))}
              </select>
            </div>
            {orders.length === 0 ? (
              <p className="text-sm text-slate-500">No orders found.</p>
            ) : (
              <div className="space-y-3">
                {orders.map((o) => (
                  <div key={o.id} className="rounded-xl border border-slate-100 p-4">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold">Order #{o.id} · {o.restaurantName} · ₹{Number(o.totalAmount).toFixed(2)}</span>
                      <StatusBadge status={o.status} />
                    </div>
                    <p className="mt-1 text-xs text-slate-500">
                      {o.deliveryName} ({o.deliveryPhone}) · {o.deliveryLine1} · {o.paymentMethod}
                    </p>
                    {o.items?.length > 0 && (
                      <p className="mt-1.5 text-xs font-medium text-slate-700">
                        {o.items.map((it) => `${it.quantity}x ${it.itemName}`).join(', ')}
                      </p>
                    )}
                    <div className="mt-3 flex flex-wrap gap-2">
                      {o.status === 'PLACED' && (
                        <>
                          <button onClick={() => updateOrderStatus(o.id, 'ACCEPTED')} className="rounded-lg bg-indigo-600 px-3 py-1 text-xs font-semibold text-white">Accept</button>
                          <button onClick={() => updateOrderStatus(o.id, 'REJECTED')} className="rounded-lg bg-rose-600 px-3 py-1 text-xs font-semibold text-white">Reject</button>
                        </>
                      )}
                      {o.status === 'ACCEPTED' && (
                        <button onClick={() => updateOrderStatus(o.id, 'PREPARING')} className="rounded-lg bg-purple-600 px-3 py-1 text-xs font-semibold text-white">Start Preparing</button>
                      )}
                      {o.status === 'PREPARING' && (
                        <button onClick={() => updateOrderStatus(o.id, 'READY_FOR_PICKUP')} className="rounded-lg bg-cyan-600 px-3 py-1 text-xs font-semibold text-white">Mark Ready</button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="space-y-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="text-lg font-bold text-slate-900">Menu Management</h2>
            <form onSubmit={createCategory} className="flex gap-2">
              <input required placeholder="New Category Name" value={newCat} onChange={(e) => setNewCat(e.target.value)} className="flex-1 rounded-xl border px-3 py-2 text-sm" />
              <button className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-semibold text-white">Add Category</button>
            </form>

            {menuData?.categories?.length > 0 && (
              <>
                <div className="flex flex-wrap gap-2">
                  {menuData.categories.map((c) => (
                    <span key={c.id} className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-700">
                      {c.name}
                      <button onClick={() => deleteCategory(c.id)} className="text-slate-400 hover:text-rose-600" title="Delete category">
                        ×
                      </button>
                    </span>
                  ))}
                </div>

                <form onSubmit={createMenuItem} className="grid gap-2 rounded-xl bg-slate-50 p-3 sm:grid-cols-2">
                  <select value={newItem.categoryId || menuData.categories[0]?.id} onChange={(e) => setNewItem({ ...newItem, categoryId: e.target.value })} className="rounded-lg border px-2.5 py-1.5 text-sm">
                    {menuData.categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                  </select>
                  <input required placeholder="Item Name" value={newItem.name} onChange={(e) => setNewItem({ ...newItem, name: e.target.value })} className="rounded-lg border px-2.5 py-1.5 text-sm" />
                  <input required type="number" min="1" step="0.01" placeholder="Price (₹)" value={newItem.price} onChange={(e) => setNewItem({ ...newItem, price: e.target.value })} className="rounded-lg border px-2.5 py-1.5 text-sm" />
                  <input placeholder="Description" value={newItem.description} onChange={(e) => setNewItem({ ...newItem, description: e.target.value })} className="rounded-lg border px-2.5 py-1.5 text-sm" />
                  <label className="flex items-center gap-2 text-xs text-slate-700">
                    <input type="checkbox" checked={newItem.veg} onChange={(e) => setNewItem({ ...newItem, veg: e.target.checked })} />
                    Vegetarian
                  </label>
                  <button className="rounded-lg bg-brand-500 px-3 py-1.5 text-xs font-semibold text-white">Add Menu Item</button>
                </form>
              </>
            )}

            {editingItem && (
              <form onSubmit={saveEditedItem} className="grid gap-2 rounded-xl border border-brand-200 bg-brand-50/40 p-3 sm:grid-cols-2">
                <input required value={editingItem.name} onChange={(e) => setEditingItem({ ...editingItem, name: e.target.value })} className="rounded-lg border px-2.5 py-1.5 text-sm" />
                <input required type="number" min="1" step="0.01" value={editingItem.price} onChange={(e) => setEditingItem({ ...editingItem, price: e.target.value })} className="rounded-lg border px-2.5 py-1.5 text-sm" />
                <input value={editingItem.description || ''} onChange={(e) => setEditingItem({ ...editingItem, description: e.target.value })} className="sm:col-span-2 rounded-lg border px-2.5 py-1.5 text-sm" />
                <div className="sm:col-span-2 flex justify-end gap-2">
                  <button type="button" onClick={() => setEditingItem(null)} className="rounded-lg border px-3 py-1 text-xs">Cancel</button>
                  <button className="rounded-lg bg-brand-500 px-3 py-1 text-xs font-semibold text-white">Save Item</button>
                </div>
              </form>
            )}

            <div className="max-h-96 space-y-2 overflow-y-auto">
              {menuData?.items?.map((item) => (
                <div key={item.id} className="flex items-center justify-between gap-2 rounded-xl border border-slate-100 p-3 text-sm">
                  <div className="flex items-center gap-3">
                    {item.imagePath && <img src={item.imagePath} alt={item.name} className="h-10 w-10 rounded-lg object-cover" />}
                    <div>
                      <p className="font-semibold">{item.name}</p>
                      <p className="text-xs text-slate-500">{item.categoryName} · ₹{Number(item.price).toFixed(2)}</p>
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <label className="cursor-pointer rounded-lg border border-slate-200 p-1.5 text-slate-500 hover:text-brand-600" title="Upload image">
                      <Upload className="h-3.5 w-3.5" />
                      <input type="file" accept="image/jpeg,image/png,image/webp" className="hidden" onChange={(e) => uploadItemImage(item.id, e.target.files?.[0])} />
                    </label>
                    <button onClick={() => setEditingItem(item)} className="rounded-lg border border-slate-200 p-1.5 text-slate-500 hover:text-brand-600" title="Edit">
                      <Pencil className="h-3.5 w-3.5" />
                    </button>
                    <button onClick={() => deleteMenuItem(item.id)} className="rounded-lg border border-slate-200 p-1.5 text-slate-500 hover:text-rose-600" title="Delete">
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                    <button
                      onClick={() => toggleItemAvailability(item)}
                      className={`rounded-lg px-2.5 py-1 text-xs font-semibold ${
                        item.available ? 'bg-emerald-100 text-emerald-700' : 'bg-slate-200 text-slate-600'
                      }`}
                    >
                      {item.available ? 'Available' : 'Sold Out'}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
