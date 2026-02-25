#!/usr/bin/env bash
# Local test: create orders, validate payment for some, cancel others.
# Run the app and worker first, then: ./scripts/local-order-test.sh

set -e
# Include context path; override with full BASE_URL if needed (e.g. http://localhost:8082/api/pizza-system)
BASE="${BASE_URL:-http://localhost:8082/api/pizza-system}"

ORDER1=$(uuidgen | tr '[:upper:]' '[:lower:]')
ORDER2=$(uuidgen | tr '[:upper:]' '[:lower:]')
ORDER3=$(uuidgen | tr '[:upper:]' '[:lower:]')

echo "Creating 3 orders..."
curl -s -X POST "$BASE/v1/orders" -H "Content-Type: application/json" \
  -d "{\"orderId\":\"$ORDER1\",\"pizzaType\":\"MARGARITA\",\"size\":\"MEDIUM\"}" | head -c 200
echo ""
curl -s -X POST "$BASE/v1/orders" -H "Content-Type: application/json" \
  -d "{\"orderId\":\"$ORDER2\",\"pizzaType\":\"PEPPERONI\",\"size\":\"LARGE\"}" | head -c 200
echo ""
curl -s -X POST "$BASE/v1/orders" -H "Content-Type: application/json" \
  -d "{\"orderId\":\"$ORDER3\",\"pizzaType\":\"HAWAIIAN\",\"size\":\"SMALL\"}" | head -c 200
echo ""

echo "Waiting for workflow to create orders in DB..."
sleep 4

echo "Validate payment SUCCESSFUL for $ORDER1 and $ORDER2..."
curl -s -X POST "$BASE/v1/orders/$ORDER1/validate-payment" -H "Content-Type: application/json" \
  -d '{"status":"SUCCESSFUL"}' && echo " ok"
curl -s -X POST "$BASE/v1/orders/$ORDER2/validate-payment" -H "Content-Type: application/json" \
  -d '{"status":"SUCCESSFUL"}' && echo " ok"

echo "Validate payment CANCELED for $ORDER3..."
curl -s -X POST "$BASE/v1/orders/$ORDER3/validate-payment" -H "Content-Type: application/json" \
  -d '{"status":"CANCELED"}' && echo " ok"

echo "Done. Check orders: curl -s $BASE/v1/orders"
