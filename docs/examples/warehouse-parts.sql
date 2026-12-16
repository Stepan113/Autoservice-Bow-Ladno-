-- Optional sample data for a PostgreSQL demo database after Liquibase runs.
INSERT INTO parts (id, sku, name, quantity)
VALUES
    (gen_random_uuid()::text, 'DEMO-BRAKE-PAD', 'Тормозные колодки', 8),
    (gen_random_uuid()::text, 'DEMO-OIL-FILTER', 'Масляный фильтр', 14),
    (gen_random_uuid()::text, 'DEMO-SPARK-PLUG', 'Свеча зажигания', 0)
ON CONFLICT (sku) DO NOTHING;
