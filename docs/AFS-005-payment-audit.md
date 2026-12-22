# AFS-005 — Payment and order lifecycle audit

**Branch:** `ticket/AFS-005-payment-audit`
**Current state:** Backend implementation is on the branch. Focused unit tests pass. Live SePay, bank-transfer, Render, staging database, and browser checks remain unverified.

## API contract reviewed

| Operation | Route | Contract / access |
|---|---|---|
| Create order | `POST /api/orders` | Authenticated; HTTP 201 with `ApiResponse<OrderResponse>`. `paymentMethod` is `COD` or `BANK_TRANSFER`. |
| Customer orders | `GET /api/orders`, `GET /api/orders/{id}` | Authenticated; detail is limited to owner or admin. |
| Admin order status | `PUT /api/admin/orders/{id}/status` | `ROLE_ADMIN`; request contains an `OrderStatus`. |
| Confirm manual refund | `POST /api/admin/orders/{id}/confirm-refund` | `ROLE_ADMIN`; request `{ "refundReference": "..." }`; records evidence reference/time only, does not initiate a refund. |
| Admin payment reconciliation | `GET /api/admin/payments/reconciliation` | `ROLE_ADMIN`; read-only, returns up to 100 recent flagged transactions. |
| SePay webhook | `POST /api/payments/webhooks/sepay` | Public route with HMAC/timestamp verification; rejects when webhook secret is not configured or signature is invalid. |

`OrderResponse` exposes order/payment state, QR/reference/expiry, and the manual refund reference/time. VietQR URL is returned only for a pending bank-transfer payment.

## Implemented lifecycle behavior

- Order creation reserves variant stock in the transaction. An unpaid bank transfer expires after the configured window, cancels the order, and restores stock.
- A COD order cancelled before delivery restores stock. Repeating cancellation is idempotent under the order lock; cancellation after `DELIVERED` is rejected.
- Cancelling a paid bank-transfer order moves it to `REFUND_REQUIRED` and does not restore stock. An admin records manual refund evidence through the new endpoint; only then does the payment become `REFUNDED`, the order become `CANCELLED`, and stock return.
- A wrong-amount transfer remains `REVIEW_REQUIRED`. At expiry, or if an admin cancels the pending order, the order is cancelled and stock is released while the transfer remains available for reconciliation.
- Sequential duplicate SePay transaction IDs are ignored. A database unique constraint also exists for transaction ID.

## Remaining risks and limitations

- Manual refund confirmation trusts the admin-entered reference; the application does not execute or verify a bank refund. Staff must verify evidence outside the app before confirming.
- Reconciliation remains read-only; it has no resolution action for mismatched or late transfers. These transactions need an operational manual process.
- There is no full order-status transition matrix. Current guards protect terminal cancellation/refund cases, but allowed forward/backward transitions for other statuses still need a product policy.
- Concurrent duplicate webhook delivery is not covered by the unit tests. Sequential idempotency is covered; database concurrency behavior needs PostgreSQL staging verification.
- `OrderStatus` and `PaymentStatus` gained enum values; `Payment` gained `refund_reference` and `refunded_at`. Review schema update and frontend compatibility in staging before deployment. No production migration/deployment was done.

## Configuration names

`PAYMENT_EXPIRY_MINUTES`, `SEPAY_WEBHOOK_SECRET`, `SEPAY_WEBHOOK_TOLERANCE_SECONDS`, `VIETQR_BANK_ID`, `VIETQR_ACCOUNT_NUMBER`, `VIETQR_ACCOUNT_NAME`, and `VIETQR_TEMPLATE`. No values were inspected or recorded.

## Verification

Ran with JDK 21:

```powershell
.\mvnw.cmd '-Dtest=BankPaymentServiceTest,SePayWebhookSignatureVerifierTest,OrderServiceImplTest,OrderStatusLockOrderTest' test
```

Result: **13 tests passed, 0 failures, 0 errors**. These cover payment matching, sequential duplicate webhook, expiry, review-required expiry/cancellation, manual refund confirmation, COD cancellation idempotency, delivered-order cancellation rejection, lock order, and HMAC validation.

No production transaction was created. Full-suite/database-backed and preview checks remain outstanding; Manager records the full-suite limitation in the backlog.
