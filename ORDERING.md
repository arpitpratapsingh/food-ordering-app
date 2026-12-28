# Testing the ordering API

Use Java 21 and set DB_PASSWORD in the environment before starting the PostgreSQL app.
Run `./mvnw test` to use the isolated H2 test database.

Use an existing customer and an available menu item. Send JSON with Content-Type application/json.
Replace IDs with values returned in the data field.

| Method | Path | Body or purpose |
| --- | --- | --- |
| POST | /order/customerId/{customerId} | Create an empty pending order |
| POST | /api/orders/{orderId}/items | {"menuItemId":1,"quantity":2} |
| GET | /api/orders/{orderId}/items | List items |
| GET | /api/orders/{orderId}/items/{orderItemId} | Read a line |
| PATCH | /api/orders/{orderId}/items/{orderItemId} | {"quantity":3} |
| DELETE | /api/orders/{orderId}/items/{orderItemId} | Remove a line |
| GET | /order/id/{orderId} | Check recalculated total |
| POST | /api/orders/{orderId}/payment | {"paymentMethod":"UPI"} |
| GET | /api/orders/{orderId}/payment | Check payment |
| GET | /api/payments | List payments |
| GET | /api/payments/{id} | Read a payment |
| PATCH | /api/orders/{orderId}/payment?status=SUCCESS | Local simulation only |
| DELETE | /menuitem/{menuId} | Delete an unreferenced dish |

Each order uses one restaurant. Only pending orders without payment records allow edits.
Quantity changes use the current menu price. Retry failed or cancelled payments with POST.
Completion requires a successful payment. Cancel orders with PATCH /order/{orderId}/cancel. Refund successful payments before cancellation.

Payment records simulate state changes. No money moves. Manual status changes return 403 by default.
For isolated local testing only, start with --app.payments.allow-manual-status=true.
Pending payments can succeed, fail or be cancelled. Successful payments can be refunded.
Keep the app private until authentication, ownership checks and verified gateway callbacks are implemented.
