-- Datos comerciales ampliados y secuencia global de códigos SKU.
BEGIN;
ALTER TABLE products ADD COLUMN IF NOT EXISTS brand VARCHAR(80);
ALTER TABLE products ADD COLUMN IF NOT EXISTS unit_name VARCHAR(30) NOT NULL DEFAULT 'Unidad';
ALTER TABLE products ADD COLUMN IF NOT EXISTS cost_price NUMERIC(12,2);
ALTER TABLE products ADD COLUMN IF NOT EXISTS minimum_stock INTEGER NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN IF NOT EXISTS barcode VARCHAR(80);
ALTER TABLE products ADD COLUMN IF NOT EXISTS supplier_name VARCHAR(140);

CREATE SEQUENCE IF NOT EXISTS product_sku_seq START WITH 1 INCREMENT BY 1;
SELECT setval('product_sku_seq', GREATEST(COALESCE((SELECT MAX(substring(upper(sku) from '^SKU-([0-9]+)$')::bigint) FROM products), 0) + 1, 1), false);

CREATE UNIQUE INDEX IF NOT EXISTS uq_products_barcode_not_blank ON products(barcode) WHERE barcode IS NOT NULL AND btrim(barcode) <> '';
ALTER TABLE products DROP CONSTRAINT IF EXISTS products_minimum_stock_check;
ALTER TABLE products ADD CONSTRAINT products_minimum_stock_check CHECK (minimum_stock >= 0);
ALTER TABLE products DROP CONSTRAINT IF EXISTS products_cost_price_check;
ALTER TABLE products ADD CONSTRAINT products_cost_price_check CHECK (cost_price IS NULL OR cost_price >= 0);
COMMIT;
