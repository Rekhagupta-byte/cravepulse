import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Search, Star, MapPin } from 'lucide-react'
import api, { getApiError } from '../api/client'

export default function HomePage() {
  const [restaurants, setRestaurants] = useState([])
  const [search, setSearch] = useState('')
  const [city, setCity] = useState('')
  const [cuisine, setCuisine] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const fetchRestaurants = async (targetPage = page) => {
    setLoading(true)
    setError('')
    try {
      const res = await api.get('/restaurants', {
        params: { search, city, cuisine, page: targetPage, size: 9 },
      })
      const data = res.data.data
      setRestaurants(data.content)
      setTotalPages(data.totalPages)
    } catch (err) {
      setError(getApiError(err, 'Failed to load restaurants'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchRestaurants(page)
  }, [page])

  const handleSearch = (e) => {
    e.preventDefault()
    setPage(0)
    fetchRestaurants(0)
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8">
      <div className="mb-8 rounded-2xl bg-gradient-to-r from-brand-600 to-amber-500 p-8 text-white shadow-sm">
        <h1 className="text-3xl font-bold sm:text-4xl">Crave it. Track it. Enjoy it.</h1>
        <p className="mt-2 max-w-xl text-sm text-orange-50 sm:text-base">
          Discover top-rated kitchens near you with live order tracking and verified delivery.
        </p>

        <form onSubmit={handleSearch} className="mt-6 grid gap-3 sm:grid-cols-4">
          <div className="relative sm:col-span-2">
            <Search className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
            <input
              type="text"
              placeholder="Search restaurants or dishes..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="w-full rounded-xl border-0 py-2.5 pl-9 pr-3 text-sm text-slate-900 placeholder:text-slate-400 focus:ring-2 focus:ring-white"
            />
          </div>
          <input
            type="text"
            placeholder="City (e.g. Bengaluru)"
            value={city}
            onChange={(e) => setCity(e.target.value)}
            className="rounded-xl border-0 px-3 py-2.5 text-sm text-slate-900 placeholder:text-slate-400"
          />
          <div className="flex gap-2">
            <input
              type="text"
              placeholder="Cuisine"
              value={cuisine}
              onChange={(e) => setCuisine(e.target.value)}
              className="w-full rounded-xl border-0 px-3 py-2.5 text-sm text-slate-900 placeholder:text-slate-400"
            />
            <button
              type="submit"
              className="rounded-xl bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white hover:bg-slate-800"
            >
              Go
            </button>
          </div>
        </form>
      </div>

      {error && (
        <div className="mb-6 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-48 animate-pulse rounded-2xl bg-slate-200" />
          ))}
        </div>
      ) : restaurants.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <p className="text-base font-medium text-slate-700">No restaurants matched your filters.</p>
          <p className="mt-1 text-sm text-slate-500">Try clearing the city or cuisine filter.</p>
        </div>
      ) : (
        <>
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {restaurants.map((r) => (
              <Link
                key={r.id}
                to={`/restaurants/${r.id}`}
                className="group flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md"
              >
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <h2 className="text-lg font-bold text-slate-900 group-hover:text-brand-600">
                      {r.name}
                    </h2>
                    <span className="inline-flex items-center gap-1 rounded-lg bg-emerald-50 px-2 py-0.5 text-xs font-semibold text-emerald-700">
                      <Star className="h-3.5 w-3.5 fill-emerald-500 text-emerald-500" />
                      {Number(r.averageRating || 0).toFixed(1)}
                    </span>
                  </div>
                  <p className="mt-1 text-xs font-medium uppercase tracking-wide text-brand-600">
                    {r.cuisine}
                  </p>
                  <p className="mt-2 line-clamp-2 text-sm text-slate-600">{r.description}</p>
                </div>

                <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-500">
                  <span className="inline-flex items-center gap-1">
                    <MapPin className="h-3.5 w-3.5" />
                    {r.city}
                  </span>
                  <span
                    className={`font-semibold ${r.open ? 'text-emerald-600' : 'text-rose-500'}`}
                  >
                    {r.open ? 'Open Now' : 'Closed'}
                  </span>
                </div>
              </Link>
            ))}
          </div>

          {totalPages > 1 && (
            <div className="mt-8 flex justify-center gap-2">
              <button
                disabled={page === 0}
                onClick={() => setPage((p) => p - 1)}
                className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm disabled:opacity-50"
              >
                Previous
              </button>
              <span className="px-3 py-1.5 text-sm text-slate-600">
                Page {page + 1} of {totalPages}
              </span>
              <button
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm disabled:opacity-50"
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  )
}
