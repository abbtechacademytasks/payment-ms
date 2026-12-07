-- Demo account IDs 1–4 match account-ms. Payment IDs 1–20 are reserved for seeds.
INSERT INTO payments (id, account_id, account_number, amount, currency, description, status, created_at)
OVERRIDING SYSTEM VALUE
SELECT seed.id, account.id, account.number, seed.id * 2.50, account.currency,
       'Demo payment ' || seed.id, 'COMPLETED', TIMESTAMP '2026-12-01 09:00:00' + seed.id * INTERVAL '1 minute'
FROM generate_series(1, 20) AS seed(id)
JOIN (VALUES (1, 'AZ0000000000000001', 'AZN'),
             (2, 'AZ0000000000000002', 'AZN'),
             (3, 'AZ0000000000000003', 'USD'),
             (4, 'AZ0000000000000004', 'USD')) AS account(id, number, currency)
  ON account.id = (seed.id - 1) % 4 + 1
ON CONFLICT (id) DO NOTHING;
