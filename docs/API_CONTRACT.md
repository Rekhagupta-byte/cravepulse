# CravePulse API Contract (`/api/v1`)

All responses use the standard envelope:

```json
{
  "success": true,
  "message": "Operation succeeded",
  "data": {},
  "timestamp": "2026-12-30T01:55:00Z"
}
```

Errors use:

```json
{
  "timestamp": "2026-12-30T01:55:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Validation failed",
  "fieldErrors": {
    "email": "must be a well-formed email address"
  }
}
```

## Endpoints

### Auth (`/api/v1/auth`)
- `POST /auth/register` (Public; roles: `CUSTOMER`, `RESTAURANT_OWNER`, `DELIVERY_PARTNER` — `ADMIN` rejected with `403`) -> `201` `{ token, user }`
- `POST /auth/login` (Public, rate-limited) -> `200` `{ token, user }` | `401` | `403` (blocked)
- `POST /auth/forgot-password` (Public, rate-limited) -> `200` (single-use 15m token)
- `POST /auth/reset-password` (Public) -> `200` | `400` (expired/used/invalid)
- `GET /auth/me` (Authenticated) -> `200` `UserResponse`

### Addresses (`/api/v1/addresses`) — `CUSTOMER`
- `GET /addresses` -> `200` `List<AddressResponse>`
- `POST /addresses` -> `201` `AddressResponse`
- `PUT /addresses/{id}` -> `200` `AddressResponse`
- `DELETE /addresses/{id}` -> `200`
- `PATCH /addresses/{id}/default` -> `200` `AddressResponse`

### Restaurants (`/api/v1/restaurants`)
- `GET /restaurants?search=&cuisine=&city=&page=0&size=10` (Public, cached 10m) -> `200` `PagedResponse<RestaurantResponse>`
- `GET /restaurants/{id}` (Public) -> `200` `RestaurantResponse`
- `GET /restaurants/{id}/menu` (Public, cached 10m) -> `200` `RestaurantMenuResponse`
- `GET /owner/restaurant` (`RESTAURANT_OWNER`) -> `200` `RestaurantResponse`
- `POST /owner/restaurant` (`RESTAURANT_OWNER`) -> `201` `RestaurantResponse`
- `PUT /owner/restaurant` (`RESTAURANT_OWNER`) -> `200` `RestaurantResponse`
- `PATCH /owner/restaurant/open` (`RESTAURANT_OWNER`) -> `200` `RestaurantResponse`

### Menu & Categories (`/api/v1/owner`) — `RESTAURANT_OWNER`
- `POST /owner/categories` -> `201` `CategoryResponse`
- `PUT /owner/categories/{id}` -> `200` `CategoryResponse`
- `DELETE /owner/categories/{id}` -> `200`
- `POST /owner/menu-items` -> `201` `MenuItemResponse`
- `PUT /owner/menu-items/{id}` -> `200` `MenuItemResponse`
- `DELETE /owner/menu-items/{id}` -> `200`
- `POST /owner/menu-items/{id}/image` (multipart) -> `200` `MenuItemResponse`

### Cart (`/api/v1/cart`) — `CUSTOMER`
- `GET /cart` -> `200` `CartResponse`
- `DELETE /cart` -> `200`
- `POST /cart/items` (`{ menuItemId, quantity, clearExisting? }`) -> `200` `CartResponse` | `409` (`CART_RESTAURANT_MISMATCH`)
- `PUT /cart/items/{id}` -> `200` `CartResponse`
- `DELETE /cart/items/{id}` -> `200` `CartResponse`

### Orders (`/api/v1/orders`) — `CUSTOMER`
- `POST /orders` (`{ addressId, paymentMethod, idempotencyKey }`) -> `201` `OrderResponse` (idempotent on `(customerId, idempotencyKey)`)
- `GET /orders?page=0&size=10` -> `200` `PagedResponse<OrderResponse>`
- `GET /orders/{id}` -> `200` `OrderDetailResponse` (includes `deliveryCode` only for owning customer!)
- `POST /orders/{id}/cancel` (`{ reason }`) -> `200` `OrderResponse` | `409`

### Owner Orders (`/api/v1/owner/orders`) — `RESTAURANT_OWNER`
- `GET /owner/orders?status=&page=0&size=10` -> `200` `PagedResponse<OrderResponse>`
- `PATCH /owner/orders/{id}/status` (`{ status, reason? }`) -> `200` `OrderResponse`
- `GET /owner/analytics` -> `200` `OwnerSalesSummaryResponse`

### Delivery (`/api/v1/delivery`) — `DELIVERY_PARTNER`
- `GET /delivery/profile` -> `200` `DeliveryProfileResponse`
- `PATCH /delivery/availability` (`{ isOnline }`) -> `200` `DeliveryProfileResponse`
- `GET /delivery/orders` (eligible `READY_FOR_PICKUP` + current active order) -> `200` `DeliveryOrdersResponse`
- `POST /delivery/orders/{id}/accept` -> `200` `OrderResponse` | `409`
- `POST /delivery/orders/{id}/pickup` -> `200` `OrderResponse`
- `POST /delivery/orders/{id}/deliver` (`{ deliveryCode }`) -> `200` `OrderResponse` | `400`
- `GET /delivery/earnings` -> `200` `DeliveryEarningsResponse`

### Payments (`/api/v1/payments`)
- `POST /payments/verify` (`CUSTOMER`) -> `200` `OrderResponse`
- `POST /payments/retry/{orderId}` (`CUSTOMER`) -> `200` `PaymentInitiationResponse`
- `POST /payments/webhook` (Public, HMAC-SHA256 `X-Razorpay-Signature` verified, idempotent) -> `200`

### Reviews (`/api/v1/orders/{id}/review`) — `CUSTOMER`
- `POST /orders/{id}/review` (`{ rating, comment }`) -> `201` `ReviewResponse` | `409`

### Admin (`/api/v1/admin`) — `ADMIN`
- `GET /admin/dashboard` -> `200` `AdminDashboardResponse`
- `GET /admin/users?page=0&size=20` -> `200` `PagedResponse<UserResponse>`
- `PATCH /admin/users/{id}/status` (`{ active }`) -> `200` `UserResponse`
- `GET /admin/restaurants?status=&page=0&size=20` -> `200` `PagedResponse<RestaurantResponse>`
- `PATCH /admin/restaurants/{id}/approval` (`{ status }`) -> `200` `RestaurantResponse`
- `GET /admin/delivery-partners?status=&page=0&size=20` -> `200` `PagedResponse<DeliveryPartnerResponse>`
- `PATCH /admin/delivery-partners/{id}/approval` (`{ status }`) -> `200` `DeliveryPartnerResponse`
- `GET /admin/orders?page=0&size=20` -> `200` `PagedResponse<OrderResponse>`
