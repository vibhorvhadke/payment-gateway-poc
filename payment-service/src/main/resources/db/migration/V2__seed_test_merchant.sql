-- Test merchant for local development.
-- API key authentication will be implemented in Phase 4.
INSERT INTO merchant (id, name, api_key_id, api_key_secret_hash, webhook_url, webhook_secret, status)
VALUES ('merch_test_001',
        'Test Merchant Pvt Ltd',
        'key_test_001',
        'NOT_SET',
        'http://localhost:9090/webhooks',
        'whsec_test_001',
        'ACTIVE');