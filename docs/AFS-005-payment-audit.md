# AFS-005 — Payment and order audit

Status: code and unit test audit complete. No live webhook, bank transfer, production data, or browser flow was used.

## Frontend API contract

| Operation | Route | Data |
|---|---|---|
| Create order | POST `/api/orders` | Request: receiverName, receiverPhone, shippingAddress, paymentMethod (`COD` or `BANK_TRANSFER`). Response `ApiResponse<OrderResponse>` |
| My orders | GET `/api/orders` | `ApiResponse<OrderResponse[]>` |
| Order detail | GET `/api/orders/{id}` | `ApiResponse<OrderResponse>`; owner or admin only |
| Admin order status | PUT `/api/admin/orders/{id}/status` | Request `{ "status": "..." }`; response `OrderResponse` |
| Admin reconciliation | GET `/api/admin/payments/reconciliation` | Up to 100 review items |

`OrderResponse` fields: `id`, `orderCode`, `totalAmount`, `status`, `paymentMethod`, `paymentStatus`, `paymentReference`, `paymentExpiresAt`, `paymentQrUrl`, recipient/address fields, `createdAt`, `items`. `paymentQrUrl` is only returned for `BANK_TRANSFER` while payment is `PENDING`. The customer should treat `paymentStatus=PAID` as payment confirmation; `status=CONFIRMED` is set when a valid incoming webhook matches exact amount, account, reference, and an unexpired pending order.

The backend reserves stock at order creation. For bank transfer it creates a pending payment with 15-minute default expiry. Expired pending payments cancel the order and release stock. Duplicate SePay IDs are ignored. Invalid signature is rejected by the webhook controller.

## Confirmed gaps and risks

1. `OrderServiceImpl.updateOrderStatus` changes a COD order to `CANCELLED` without restoring reserved inventory. It also does not prevent repeated transitions. A refund/cancellation and stock-restoration policy needs Product Owner approval before changing all status transitions.
2. An incoming transfer with the correct reference/account but wrong amount moves payment to `REVIEW_REQUIRED` while order stays `PENDING`. The expiry scheduler selects only `PENDING` payments, so this order's reserved stock is held until an operator resolves it. There is currently no admin resolution endpoint; the reconciliation endpoint is read-only.
3. A bank transfer arriving after expiry is stored for reconciliation and the order is cancelled with stock released. Actual refund/credit handling remains manual and unspecified.
4. Live SePay payload format and mail/bank configuration cannot be proven from unit tests. Test with a non-production integration environment before release.

## Verification

`BankPaymentServiceTest` and `SePayWebhookSignatureVerifierTest` pass on JDK 21. Covered: exact payment confirms, duplicate ID ignored, wrong amount flagged, expiry releases inventory, signature checks. No integration or browser verification performed.

Relevant configuration names should be read from `application.yaml` before preview; do not record values.
