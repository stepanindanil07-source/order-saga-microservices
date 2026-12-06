#!/usr/bin/env bash
# End-to-end check of the whole saga against a running stack:
#   product -> stock -> order -> RESERVED -> pay -> PAID -> SHIPPED -> DELIVERED
# Usage: docker compose up -d --build --wait && ./scripts/smoke.sh
# Needs: curl, jq. Exits non-zero on the first failed step.
set -euo pipefail

WAREHOUSE=${WAREHOUSE_URL:-http://localhost:8080}
ORDERS=${ORDER_URL:-http://localhost:8081}
PAYMENTS=${PAYMENT_URL:-http://localhost:8082}
DELIVERY=${DELIVERY_URL:-http://localhost:8083}
RUN=$(date +%s)
JSON='Content-Type: application/json'

step() { printf '\n==> %s\n' "$*"; }
fail() { printf 'FAILED: %s\n' "$*" >&2; exit 1; }

# wait_for_status <order id> <status> <timeout seconds>
wait_for_status() {
  local id=$1 want=$2 timeout=$3 status=""
  for _ in $(seq 1 "$timeout"); do
    status=$(curl -fs "$ORDERS/orders/$id" | jq -r .status)
    [[ "$status" == "$want" ]] && { echo "    order $id: $status"; return 0; }
    sleep 1
  done
  fail "order $id is $status, expected $want after ${timeout}s"
}

step "Create product and activate it"
PRODUCT_ID=$(curl -fs -X POST "$WAREHOUSE/warehouse/products" -H "$JSON" -H "Idempotency-Key: smoke-product-$RUN" \
  -d "{\"name\":\"Smoke keyboard\",\"sku\":\"smoke-$RUN\",\"price\":1500.00}" | jq -r .id)
curl -fs -o /dev/null -X PATCH "$WAREHOUSE/warehouse/products/$PRODUCT_ID/activate"
echo "    product $PRODUCT_ID"

step "Add 10 items to stock"
curl -fs -X POST "$WAREHOUSE/warehouse/stocks/$PRODUCT_ID" -H "$JSON" -d '{"quantity":10}' \
  | jq -c '{quantity, reserved, available}'

step "Create order for 2 items"
ORDER_ID=$(curl -fs -X POST "$ORDERS/orders" -H "$JSON" -H "Idempotency-Key: smoke-order-$RUN" \
  -d "{\"customerId\":1,\"items\":[{\"productId\":$PRODUCT_ID,\"quantity\":2}]}" | jq -r .id)
echo "    order $ORDER_ID"
wait_for_status "$ORDER_ID" RESERVED 30

step "Pay the order"
curl -fs -o /dev/null -X POST "$ORDERS/orders/$ORDER_ID/pay" -H "Idempotency-Key: smoke-pay-$RUN"
wait_for_status "$ORDER_ID" PAID 30
curl -fs "$PAYMENTS/payments/by-order/$ORDER_ID" | jq -c '{id, amount, status}'

step "Stock is written off after payment"
for _ in $(seq 1 15); do
  STOCK=$(curl -fs "$WAREHOUSE/warehouse/stocks/$PRODUCT_ID")
  [[ $(jq .quantity <<<"$STOCK") == 8 ]] && break
  sleep 1
done
jq -c '{quantity, reserved, available}' <<<"$STOCK"
[[ $(jq .quantity <<<"$STOCK") == 8 && $(jq .reserved <<<"$STOCK") == 0 ]] || fail "stock was not written off"

step "Delivery: shipped and delivered"
wait_for_status "$ORDER_ID" SHIPPED 60
wait_for_status "$ORDER_ID" DELIVERED 60
curl -fs "$DELIVERY/shipments?orderId=$ORDER_ID" | jq -c '{id, status, eta, history: [.history[].to]}'

step "Cancelling a delivered order is refused with 409"
CODE=$(curl -s -o /dev/null -w '%{http_code}' -X PATCH "$ORDERS/orders/$ORDER_ID/cancel")
[[ "$CODE" == 409 ]] || fail "expected 409, got $CODE"
echo "    409"

printf '\nSMOKE TEST PASSED\n'
