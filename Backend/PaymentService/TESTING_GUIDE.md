# Quick Testing Guide - Payment Service

## Start the Service

### Option 1: Production-like (15 second delay)
```bash
cd PaymentService
./mvnw spring-boot:run
```

### Option 2: Development (5 second delay - faster testing)
```bash
cd PaymentService
./mvnw spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=dev'
```

---

## Test 1: Successful UPI Payment (Amount < 50,000)

**Step 1: Initiate payment**
```bash
curl -X POST http://localhost:2004/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceId": "inv_success_001",
    "amount": 5000,
    "currency": "INR",
    "provider": "UPI",
    "idempotencyKey": "test-001"
  }'
```

**Expected Response (Immediately):**
```json
{
  "paymentId": 1,
  "providerPaymentId": null,
  "status": "INITIATED",
  "message": "Payment initiated. Processing will start shortly. Check status by calling GET /payments/{id}"
}
```

**Step 2: Poll for status (after ~5-15 seconds depending on profile)**
```bash
curl http://localhost:2004/payments/1
```

**Expected Response:**
```json
{
  "paymentId": 1,
  "providerPaymentId": "UPI_a1b2c3d4",
  "status": "SUCCESS",
  "message": "Payment completed successfully!"
}
```

---

## Test 2: Failed Payment - UPI Limit Exceeded (Amount > 50,000)

**Step 1: Initiate payment with amount > 50,000**
```bash
curl -X POST http://localhost:2004/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceId": "inv_fail_001",
    "amount": 100000,
    "currency": "INR",
    "provider": "UPI",
    "idempotencyKey": "test-002"
  }'
```

**Expected Response (Immediately):**
```json
{
  "paymentId": 2,
  "providerPaymentId": null,
  "status": "INITIATED",
  "message": "Payment initiated. Processing will start shortly. Check status by calling GET /payments/{id}"
}
```

**Step 2: Poll for status (after ~5-15 seconds)**
```bash
curl http://localhost:2004/payments/2
```

**Expected Response:**
```json
{
  "paymentId": 2,
  "providerPaymentId": "UPI_x9y8z7w6",
  "status": "FAILED",
  "message": "Payment failed. Please try again or contact support."
}
```

---

## Test 3: Net Banking - Special Failure (Amount % 13 == 0)

Net Banking has edge case: fails if amount is divisible by 13

**Step 1: Initiate with amount = 26,000 (divisible by 13)**
```bash
curl -X POST http://localhost:2004/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceId": "inv_netbank_001",
    "amount": 26000,
    "currency": "INR",
    "provider": "NETBANKING",
    "idempotencyKey": "test-003"
  }'
```

**Expected Response:** INITIATED

**Step 2: Check status after delay**
```bash
curl http://localhost:2004/payments/3
```

**Expected Response:** FAILED (simulating bank error)

---

## Test 4: Check Payment by Invoice ID

**Get all payments for an invoice:**
```bash
curl http://localhost:2004/payments/invoice/inv_success_001
```

**Expected Response:**
```json
[
  {
    "paymentId": 1,
    "providerPaymentId": "UPI_a1b2c3d4",
    "status": "SUCCESS",
    "message": null
  }
]
```

**Get latest payment for an invoice:**
```bash
curl http://localhost:2004/payments/invoice/inv_success_001/latest
```

---

## Test 5: Idempotency - Same Request Twice

**Request 1 (first time):**
```bash
curl -X POST http://localhost:2004/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceId": "inv_idem_001",
    "amount": 5000,
    "currency": "INR",
    "provider": "UPI",
    "idempotencyKey": "idem-key-1"
  }'
```

Response: `"paymentId": 4, "status": "INITIATED"`

**Request 2 (immediately send same request again):**
```bash
curl -X POST http://localhost:2004/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceId": "inv_idem_001",
    "amount": 5000,
    "currency": "INR",
    "provider": "UPI",
    "idempotencyKey": "idem-key-1"
  }'
```

Response: `"paymentId": 4, "status": "INITIATED"` ✅ Same payment - NOT duplicated!

---

## Test 6: Watch State Transitions in Real-Time

**In one terminal - start monitoring:**
```bash
# Start a polling loop that checks every 2 seconds for 30 seconds
for i in {1..15}; do
  echo "=== Poll $i ($(date)) ==="
  curl -s http://localhost:2004/payments/1 | jq '.status, .message'
  sleep 2
done
```

**In another terminal - initiate payment:**
```bash
curl -X POST http://localhost:2004/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceId": "inv_watch_001",
    "amount": 5000,
    "currency": "INR",
    "provider": "UPI",
    "idempotencyKey": "test-watch-001"
  }' | jq
```

**Expected state transitions in first terminal:**
```
Poll 1: "INITIATED"
Poll 2: "INITIATED"
Poll 3: "INITIATED"
Poll 4: "INITIATED"
Poll 5: "INITIATED"
Poll 6: "INITIATED"
Poll 7: "PROCESSING"          ← Status changed!
Poll 8: "PROCESSING"
Poll 9: "PROCESSING"
Poll 10: "SUCCESS"            ← Final state reached!
Poll 11: "SUCCESS"
...
```

---

## Configuration: How to Adjust Processing Delay

### Edit `PaymentService/src/main/resources/application.properties`

Default is 15 seconds for production:
```properties
payment.processing.delay-ms=15000
```

Change to 3 seconds for quicker testing:
```properties
payment.processing.delay-ms=3000
```

### Edit `PaymentService/src/main/resources/application-dev.properties`

Dev profile is 5 seconds (good balance):
```properties
payment.processing.delay-ms=5000
```

---

## Provider Rules Reference

### UPI Provider
- ✅ Succeeds if: amount < 50,000
- ❌ Fails if: amount >= 50,000

### NET BANKING Provider
- ✅ Succeeds if: amount < 100,000 AND amount % 13 != 0
- ❌ Fails if: amount >= 100,000 OR amount % 13 == 0

---

## Database Inspection

**View all payments:**
```bash
# If you have mysql-client installed:
mysql -u root -p payment_db -e "SELECT id, invoice_id, status, amount, provider, created_at, updated_at FROM payments;"
```

Or use your MySQL GUI tool (DBeaver, MySQL Workbench, etc.)

---

## Troubleshooting

### Payment stuck in INITIATED/PROCESSING?

**Check logs:**
```bash
# Grep for payment errors in logs
tail -f PaymentService/target/logs/application.log | grep -i payment
```

**Check if @Async is working:**
- Service must have `@EnableAsync` (check if missing)
- Thread pool must have capacity

### Provider validation failing?

**Check provider field:**
- Must be "UPI" or "NETBANKING" (case-insensitive)
- No other values accepted

**Check amount field:**
- UPI: must be < 50,000
- NET BANKING: must be < 100,000 and NOT divisible by 13

### Duplicate payment error?

**Error message:** "Invoice already paid"

This means there's already a SUCCESS payment for this invoice. Try with a different invoiceId.

---

## Integration Test: Full Billing Flow

**Step 1: Initiate payment in Payment Service**
```bash
PAYMENT_ID=$(curl -s -X POST http://localhost:2004/payments/charge \
  -H "Content-Type: application/json" \
  -d '{
    "invoiceId": "inv_integration_001",
    "amount": 10000,
    "currency": "INR",
    "provider": "UPI",
    "idempotencyKey": "int-test-001"
  }' | jq '.paymentId')

echo "Payment ID: $PAYMENT_ID"
```

**Step 2: Wait for processing (adjust time based on your delay config)**
```bash
sleep 20  # Wait 20 seconds for 15-second delay + buffer
```

**Step 3: Check if Billing Service can see SUCCESS status**
```bash
# (If Billing Service calls Payment Service via Feign client)
curl http://localhost:2003/invoices/inv_integration_001  # or equivalent
```

---

## Summary of Status Meanings

| Status     | Meaning | Can Query | Action |
|------------|---------|-----------|--------|
| INITIATED  | Just created, processing starting | Yes | Poll again in 5-10s |
| PROCESSING | Being validated & processed | Yes | Poll again in 5-10s |
| SUCCESS    | Payment complete, move forward ✅ | Yes | Billing service marks invoice PAID |
| FAILED     | Could not process ❌ | Yes | Billing service marks invoice FAILED, notify user |

