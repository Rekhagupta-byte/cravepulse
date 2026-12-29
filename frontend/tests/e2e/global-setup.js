import { setTimeout as delay } from 'node:timers/promises'

export default async function globalSetup() {
  const apiUrl = process.env.E2E_BACKEND_URL || 'http://localhost:8080/api/v1/config/public'
  const deadline = Date.now() + 90_000
  let lastError = 'backend did not respond'

  while (Date.now() < deadline) {
    try {
      const response = await fetch(apiUrl)
      if (response.ok) return
      lastError = `backend API returned HTTP ${response.status}`
    } catch (error) {
      lastError = error.message
    }
    await delay(1000)
  }

  throw new Error(`QuickBite API is not reachable at ${apiUrl}: ${lastError}. Start backend before running Playwright.`)
}
