# AFS-005 implementation handoff

Branch: `ticket/AFS-005-payment-audit`. This supplements the earlier audit. It does not assert a bank transfer or refund actually happened.

## API changes for frontend

- `OrderResponse.status` can now be `REFUND_REQUIRED`. `paymentStatus` can be `REFUND_REQUIRED` or `REFUNDED`. Existing values remain.
- Admin `PUT /api/admin/orders/{id}/status` with `CANCELLED` on a paid bank transfer changes order and payment to `REFUND_REQUIRED`. The order is **not** cancelled yet and stock is not restored at this step.
- Admin `POST /api/admin/orders/{id}/confirm-refund` with `{ "refundReference": "manual evidence reference" }` is available only in `REFUND_REQUIRED`. It records the supplied manual reference/time, sets payment `REFUNDED`, cancels the order and restores stock. It does not initiate or verify a transfer. Only a staff member who has independently checked refund evidence should call it. `OrderResponse` adds `refundReference` and `refundedAt`.
- COD cancellation before delivery restores stock. Repeated cancellation is idempotent at the order state level. Delivered cancellation is rejected pending a separate returns policy.
- `REVIEW_REQUIRED` payment past expiry cancels its pending order and restores stock while preserving `REVIEW_REQUIRED` and the transaction for reconciliation. Admin cancellation of a pending order in `REVIEW_REQUIRED` has the same stock behavior.

## Release and review risks

- Enums are stored as strings; adding enum values requires frontend and admin UI handling before any deployment. Old rows retain their current values. Hibernate `ddl-auto=update` would add `refund_reference` and `refunded_at` columns at startup; staging schema/backup and deployment order must be reviewed before release.
- The manual refund endpoint records an operator-entered reference as evidence; it cannot confirm bank settlement. A workflow for verifying the reference outside the app is required before user acceptance.
- Bank-transfer admin status updates now take the payment row lock before the order row lock, matching webhook, expiry, and manual refund processing. The initial order read is unlocked and used only to choose the locking path; payment method is not changed by the application. COD updates lock the order only. A lock-order regression test checks the admin path. Database integration/load verification is still needed for cross-order inventory contention.
- Live webhook, bank transfer, migration and browser flows remain unverified. No production action performed.
