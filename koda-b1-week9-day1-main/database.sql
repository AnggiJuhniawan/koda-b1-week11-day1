-- CREATE DATABASE koda_store;
-- CREATE DATABASE koda_store_test;
-- ALTER USER postgres WITH PASSWORD 'postgres';
-- DROP DATABASE koda_store;
-- SELECT p.id, p.name AS product_name,
--     c.id AS category_id, c.name AS category_name
-- FROM products AS p
-- LEFT JOIN categories AS c
--     ON p.category_id = c.id
-- ORDER BY p.id;

-- INSERT INTO categories(name)
-- VALUES
--     ('DEMO N1 Electronics'),
--     ('DEMO N1 Fashion'),
--     ('DEMO N1 Furniture'),
--     ('DEMO N1 Sport')
-- ON CONFLICT (name) DO NOTHING;

-- INSERT INTO products (name, price, stock, category_id)
-- SELECT
--     seed.product_name,
--     seed.price,
--     seed.stock,
--     c.id
-- FROM (
--     VALUES
--         ('DEMO N1 Keyboard', 30000.00, 10, 'DEMO N1 Electronics'),
--         ('DEMO N1 T-Shirt', 44000.00, 20, 'DEMO N1 Fashion'),
--         ('DEMO N1 Table', 55000.00, 55, 'DEMO N1 Furniture'),
--         ('DEMO N1 Football', 66000.00, 66, 'DEMO N1 Sport')
-- ) AS seed(product_name, price, stock, category_name)
-- JOIN categories c
--     ON c.name = seed.category_name
-- RETURNING id, name, category_id;

-- DATABASE INDEXING
-- SELECT tablename,
--     indexname,
--     indexdef
-- FROM pg_indexes
-- WHERE schemaname = 'public'
-- AND tablename = 'products';

-- CREATE TEMP TABLE demo_product_index(
--     id BIGINT PRIMARY KEY,
--     name VARCHAR(120) NOT NULL,
--     category_id BIGINT NOT NULL,
--     price NUMERIC(14, 2) NOT NULL
-- );

-- INSERT INTO demo_product_index(
--     id, name, category_id, price
-- )
-- SELECT
--     n,
--     'Demo Product ' || n,
--     (n% 1000) + 1,
--     1000 + (n % 100000)
-- FROM GENERATE_SERIES(1, 200000) AS series(n);

-- CREATE INDEX idx_demo_category
-- ON demo_product_index (category_id);

-- ANALYZE demo_product_index;

-- EXPLAIN ANALYZE
-- EXPLAIN (ANALYZE, BUFFERS)

-- SELECT id, name, price
-- FROM demo_product_index
-- WHERE category_id = 5
-- ORDER BY id ASC
-- LIMIT 20;

-- Composite Index
-- CREATE INDEX idx_demo_category_id
-- ON demo_product_index(category_id, id);
-- ANALYZE demo_product_index;
-- DROP TABLE demo_product_index;

-- SELECT
--     p.id,
--     p.name,
--     p.category_id,
--     c.name AS category_name

-- FROM products p

-- LEFT JOIN categories c
--     ON p.category_id = c.id

-- ORDER BY p.id;

-- DELETE FROM flyway_schema_history WHERE version = '7';
-- SELECT id, name, stock, version FROM products ORDER BY id;

-- SELECT COUNT(*) AS total_reservations FROM stock_reservations;

-- SELECT COUNT(*) AS total_notifications FROM resevation_notifications;
-- Select id, name, stock, version from products order by id;

DELETE FROM reservation_notifications
WHERE id IN (1, 3, 4, 5, 6, 7);

SELECT id, event_id, status, created_at FROM reservation_notifications
WHERE status = 'UNKNOWN'
ORDER BY id;
