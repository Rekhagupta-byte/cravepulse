import axios from 'axios'

const api = axios.create({
  baseURL: '/api/v1',
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('cp_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function getApiError(err, fallback = 'Something went wrong') {
  const data = err?.response?.data
  if (data?.fieldErrors) {
    const first = Object.entries(data.fieldErrors)
      .map(([k, v]) => `${k}: ${v}`)
      .join(', ')
    if (first) return first
  }
  return data?.message || err?.message || fallback
}

export default api

export const formatMoney = (amount, currency = 'INR') => new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(Number(amount || 0))

