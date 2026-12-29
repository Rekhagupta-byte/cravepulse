import { test, expect } from '@playwright/test'

const email = process.env.E2E_CUSTOMER_EMAIL || 'customer@cravepulse.local'
const password = process.env.E2E_CUSTOMER_PASSWORD || 'Password123'

test('home page loads restaurants and search controls', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: /crave it/i })).toBeVisible()
  await expect(page.getByPlaceholder('Search restaurants or dishes...')).toBeVisible()
  await expect(page.getByText('Napoli Crust')).toBeVisible()
})

test('customer can sign in and open the cart without a blank screen', async ({ page }) => {
  await page.goto('/login')
  await page.locator('input[type=email]').fill(email)
  await page.locator('input[type=password]').fill(password)
  await page.getByRole('button', { name: /sign in/i }).click()

  await expect(page).toHaveURL('http://localhost:5173/')
  await page.getByRole('link', { name: 'Cart' }).click()
  await expect(page).toHaveURL('/cart')
  await expect(page.getByRole('main')).toBeVisible()
  await expect(page.getByText(/checkout|your cart is empty/i)).toBeVisible()
  await expect(page.getByText('Order Summary')).toHaveCount(1)
})

test('checkout renders server configured fees and tax', async ({ page }) => {
  await page.goto('/login')
  await page.locator('input[type=email]').fill(email)
  await page.locator('input[type=password]').fill(password)
  await page.getByRole('button', { name: /sign in/i }).click()
  await expect(page).toHaveURL('/')
  await page.goto('/cart')

  const emptyCart = page.getByText('Your cart is empty')
  if (await emptyCart.isVisible().catch(() => false)) test.skip(true, 'Seeded customer cart is empty')
  await expect(page.getByText('Delivery Fee')).toBeVisible()
  await expect(page.getByText(/Tax \(/)).toBeVisible()
  await expect(page.getByRole('button', { name: 'Place Order' })).toBeVisible()
})

const roleAccounts = [
  { role: 'owner', email: 'owner@cravepulse.local', password: 'Password123', path: '/owner', heading: 'Restaurant Owner Dashboard' },
  { role: 'delivery partner', email: 'delivery@cravepulse.local', password: 'Password123', path: '/delivery', heading: 'Delivery Partner Hub' },
  { role: 'admin', email: 'admin@cravepulse.local', password: 'Admin1234', path: '/admin', heading: 'Admin Console' },
]

for (const account of roleAccounts) {
  test(`${account.role} can sign in and load their dashboard`, async ({ page }) => {
    await page.goto('/login')
    await page.locator('input[type=email]').fill(account.email)
    await page.locator('input[type=password]').fill(account.password)
    await page.getByRole('button', { name: /sign in/i }).click()
    await page.waitForURL(`http://localhost:5173${account.path}`)
    await expect(page.getByRole('heading', { name: account.heading })).toBeVisible()
  })
}


