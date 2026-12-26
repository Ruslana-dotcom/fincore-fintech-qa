-- The same idempotency key used more than once. Expected: no rows.
SELECT idempotency_key, COUNT(*) AS occurrences
FROM transfer
GROUP BY idempotency_key
HAVING COUNT(*) > 1;

-- Latest transfers of a test account.
SELECT id, to_account, amount, created_at
FROM transfer
WHERE from_account = 'acc-1001'
ORDER BY created_at DESC
LIMIT 20;
