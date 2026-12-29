import { createContext, useContext, useEffect, useState } from 'react'
import api from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [token, setToken] = useState(() => localStorage.getItem('cp_token'))
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('cp_token')))

  useEffect(() => {
    if (!token) {
      setLoading(false)
      return
    }
    api
      .get('/auth/me')
      .then((res) => setUser(res.data.data))
      .catch(() => {
        localStorage.removeItem('cp_token')
        setToken(null)
        setUser(null)
      })
      .finally(() => setLoading(false))
  }, [token])

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password })
    const { token: jwt, user: u } = res.data.data
    localStorage.setItem('cp_token', jwt)
    setToken(jwt)
    setUser(u)
    return u
  }

  const register = async (payload) => {
    const res = await api.post('/auth/register', payload)
    const { token: jwt, user: u } = res.data.data
    localStorage.setItem('cp_token', jwt)
    setToken(jwt)
    setUser(u)
    return u
  }

  const logout = () => {
    localStorage.removeItem('cp_token')
    setToken(null)
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, token, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
