-- ZLY 3: aplicar sobre la base existente (03 y 04 ya aplicadas).
-- Hacer backup/branch de Neon y detener escrituras del backend anterior.
-- No elimina ventas, usuarios ni productos. No reconstruye costos historicos.
BEGIN;
SELECT pg_advisory_xact_lock(3052026);
ALTER TABLE products ALTER COLUMN stock TYPE NUMERIC(14,3);
ALTER TABLE products ALTER COLUMN minimum_stock TYPE NUMERIC(14,3);
ALTER TABLE sale_items ALTER COLUMN quantity TYPE NUMERIC(14,3);
ALTER TABLE products ADD COLUMN IF NOT EXISTS wholesale_price NUMERIC(12,2) CHECK (wholesale_price > 0);
ALTER TABLE products ADD COLUMN IF NOT EXISTS wholesale_min_qty NUMERIC(14,3) CHECK (wholesale_min_qty > 0);
ALTER TABLE sale_items ADD COLUMN IF NOT EXISTS unit_snapshot VARCHAR(30);
ALTER TABLE sale_items ADD COLUMN IF NOT EXISTS cost_snapshot NUMERIC(12,2);
ALTER TABLE sale_items ADD COLUMN IF NOT EXISTS discount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount >= 0);
ALTER TABLE sales ADD COLUMN IF NOT EXISTS request_key VARCHAR(80);
ALTER TABLE sales ADD COLUMN IF NOT EXISTS request_hash VARCHAR(64);
ALTER TABLE sales ADD COLUMN IF NOT EXISTS refunded_total NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (refunded_total >= 0 AND refunded_total <= total);
ALTER TABLE sales ADD COLUMN IF NOT EXISTS cash_received NUMERIC(12,2);
ALTER TABLE sales ADD COLUMN IF NOT EXISTS cash_change NUMERIC(12,2);
CREATE UNIQUE INDEX IF NOT EXISTS zly_sale_request_uq ON sales(seller_id, request_key) WHERE request_key IS NOT NULL;
CREATE INDEX IF NOT EXISTS zly_sale_date_idx ON sales(sold_at);
CREATE INDEX IF NOT EXISTS zly_sale_seller_date_idx ON sales(seller_id,sold_at);
CREATE INDEX IF NOT EXISTS zly_sale_item_product_idx ON sale_items(product_id);

CREATE TABLE IF NOT EXISTS zly_settings (
  id INTEGER PRIMARY KEY CHECK (id=1), business_name VARCHAR(140), legal_name VARCHAR(140), ruc VARCHAR(11), address VARCHAR(200), phone VARCHAR(40), email VARCHAR(180), logo_path VARCHAR(500),
  seller_discount_limit NUMERIC(5,2) NOT NULL DEFAULT 5 CHECK (seller_discount_limit BETWEEN 0 AND 99), require_cash BOOLEAN NOT NULL DEFAULT TRUE
);
INSERT INTO zly_settings(id) VALUES(1) ON CONFLICT DO NOTHING;
CREATE TABLE IF NOT EXISTS zly_cash_sessions (
  id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id), opened_at TIMESTAMPTZ NOT NULL DEFAULT now(), closed_at TIMESTAMPTZ,
  opening_amount NUMERIC(12,2) NOT NULL CHECK (opening_amount>=0), counted_amount NUMERIC(12,2) CHECK (counted_amount>=0), expected_amount NUMERIC(12,2),
  opening_note VARCHAR(500), closing_note VARCHAR(500), closed_by BIGINT REFERENCES users(id),
  CHECK ((closed_at IS NULL AND counted_amount IS NULL AND expected_amount IS NULL) OR (closed_at IS NOT NULL AND counted_amount IS NOT NULL AND expected_amount IS NOT NULL))
);
CREATE UNIQUE INDEX IF NOT EXISTS zly_cash_one_open ON zly_cash_sessions(user_id) WHERE closed_at IS NULL;
ALTER TABLE sales ADD COLUMN IF NOT EXISTS cash_session_id BIGINT REFERENCES zly_cash_sessions(id);
CREATE INDEX IF NOT EXISTS zly_sales_cash_idx ON sales(cash_session_id);
CREATE TABLE IF NOT EXISTS zly_cash_movements (
  id BIGSERIAL PRIMARY KEY, session_id BIGINT NOT NULL REFERENCES zly_cash_sessions(id), user_id BIGINT NOT NULL REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(), kind VARCHAR(12) NOT NULL CHECK(kind IN ('IN','OUT')), amount NUMERIC(12,2) NOT NULL CHECK(amount>0), reason VARCHAR(500) NOT NULL
);
CREATE INDEX IF NOT EXISTS zly_cash_mov_idx ON zly_cash_movements(session_id);
CREATE TABLE IF NOT EXISTS zly_inventory (
  id BIGSERIAL PRIMARY KEY, product_id BIGINT NOT NULL REFERENCES products(id), user_id BIGINT REFERENCES users(id), created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  kind VARCHAR(20) NOT NULL CHECK(kind IN ('BASELINE','INITIAL','SALE','ADJUSTMENT','PURCHASE','RETURN')),
  quantity NUMERIC(14,3) NOT NULL, stock_before NUMERIC(14,3) NOT NULL CHECK(stock_before>=0), stock_after NUMERIC(14,3) NOT NULL CHECK(stock_after>=0),
  reference_id BIGINT, reason VARCHAR(500) NOT NULL, CHECK(stock_after=stock_before+quantity)
);
CREATE INDEX IF NOT EXISTS zly_inventory_product_idx ON zly_inventory(product_id,id DESC);
-- Se registra una sola vez el saldo de partida, no movimientos historicos ficticios.
INSERT INTO zly_inventory(product_id,kind,quantity,stock_before,stock_after,reason)
SELECT p.id,'BASELINE',p.stock,0,p.stock,'Saldo existente al migrar a gestion integral' FROM products p
WHERE NOT EXISTS (SELECT 1 FROM zly_inventory i WHERE i.product_id=p.id);
CREATE TABLE IF NOT EXISTS zly_categories (
  id BIGSERIAL PRIMARY KEY, name VARCHAR(80) NOT NULL UNIQUE
);
INSERT INTO zly_categories(name) SELECT DISTINCT category FROM products WHERE btrim(category)<>'' ON CONFLICT DO NOTHING;
CREATE TABLE IF NOT EXISTS zly_customers (
  id BIGSERIAL PRIMARY KEY, document_type VARCHAR(10) NOT NULL CHECK(document_type IN ('DNI','RUC')), document_number VARCHAR(20) NOT NULL,
  name VARCHAR(140) NOT NULL CHECK(btrim(name)<>''), phone VARCHAR(40), email VARCHAR(180), address VARCHAR(200), kind VARCHAR(15) NOT NULL DEFAULT 'RETAIL' CHECK(kind IN ('RETAIL','WHOLESALE','FREQUENT')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(document_type,document_number),
  CHECK ((document_type='DNI' AND document_number ~ '^[0-9]{8}$') OR (document_type='RUC' AND document_number ~ '^[0-9]{11}$'))
);
-- Solo clientes con documento y nombre validos; se conserva la venta original.
INSERT INTO zly_customers(document_type,document_number,name)
SELECT DISTINCT ON (customer_document_type,customer_document_number) customer_document_type,customer_document_number,btrim(customer_name)
FROM sales WHERE customer_name IS NOT NULL AND btrim(customer_name)<>'' AND ((customer_document_type='DNI' AND customer_document_number ~ '^[0-9]{8}$') OR (customer_document_type='RUC' AND customer_document_number ~ '^[0-9]{11}$'))
ORDER BY customer_document_type,customer_document_number,sold_at DESC,id DESC ON CONFLICT DO NOTHING;
CREATE TABLE IF NOT EXISTS zly_suppliers (
  id BIGSERIAL PRIMARY KEY, ruc VARCHAR(11) NOT NULL UNIQUE CHECK(ruc ~ '^[0-9]{11}$'), name VARCHAR(140) NOT NULL CHECK(btrim(name)<>''),
  phone VARCHAR(40), email VARCHAR(180), address VARCHAR(200), contact VARCHAR(120), active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS zly_purchases (
  id BIGSERIAL PRIMARY KEY, supplier_id BIGINT NOT NULL REFERENCES zly_suppliers(id), user_id BIGINT NOT NULL REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(), received_at TIMESTAMPTZ, received_by BIGINT REFERENCES users(id), document VARCHAR(80), note VARCHAR(500), total NUMERIC(12,2) NOT NULL CHECK(total>0),
  status VARCHAR(12) NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','RECEIVED','CANCELLED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS zly_purchase_doc_uq ON zly_purchases(supplier_id,document) WHERE document IS NOT NULL AND status<>'CANCELLED';
CREATE TABLE IF NOT EXISTS zly_purchase_items (
  id BIGSERIAL PRIMARY KEY, purchase_id BIGINT NOT NULL REFERENCES zly_purchases(id), product_id BIGINT NOT NULL REFERENCES products(id), product_name VARCHAR(140) NOT NULL,
  quantity NUMERIC(14,3) NOT NULL CHECK(quantity>0), unit_cost NUMERIC(12,2) NOT NULL CHECK(unit_cost>0), subtotal NUMERIC(12,2) NOT NULL CHECK(subtotal>0), UNIQUE(purchase_id,product_id)
);
CREATE TABLE IF NOT EXISTS zly_quotes (
  id BIGSERIAL PRIMARY KEY, seller_id BIGINT NOT NULL REFERENCES users(id), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), valid_until DATE NOT NULL,
  customer_name VARCHAR(140), customer_document_type VARCHAR(10), customer_document_number VARCHAR(20), note VARCHAR(500),
  status VARCHAR(12) NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','APPROVED','REJECTED','CONVERTED')), total NUMERIC(12,2) NOT NULL CHECK(total>0), sale_id BIGINT UNIQUE REFERENCES sales(id)
);
CREATE TABLE IF NOT EXISTS zly_quote_items (
  id BIGSERIAL PRIMARY KEY, quote_id BIGINT NOT NULL REFERENCES zly_quotes(id), product_id BIGINT NOT NULL REFERENCES products(id), product_name VARCHAR(140) NOT NULL,
  quantity NUMERIC(14,3) NOT NULL CHECK(quantity>0), unit_price NUMERIC(12,2) NOT NULL CHECK(unit_price>0), discount NUMERIC(12,2) NOT NULL CHECK(discount>=0), subtotal NUMERIC(12,2) NOT NULL CHECK(subtotal>0), UNIQUE(quote_id,product_id)
);
ALTER TABLE sales ADD COLUMN IF NOT EXISTS quote_id BIGINT REFERENCES zly_quotes(id);
CREATE UNIQUE INDEX IF NOT EXISTS zly_sale_quote_uq ON sales(quote_id) WHERE quote_id IS NOT NULL;
CREATE TABLE IF NOT EXISTS zly_returns (
  id BIGSERIAL PRIMARY KEY, sale_id BIGINT NOT NULL REFERENCES sales(id), user_id BIGINT NOT NULL REFERENCES users(id), cash_session_id BIGINT REFERENCES zly_cash_sessions(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(), reason VARCHAR(500) NOT NULL, total NUMERIC(12,2) NOT NULL CHECK(total>=0), request_key VARCHAR(80) NOT NULL, request_hash VARCHAR(64) NOT NULL, UNIQUE(user_id,request_key)
);
CREATE INDEX IF NOT EXISTS zly_returns_sale_idx ON zly_returns(sale_id);
CREATE INDEX IF NOT EXISTS zly_returns_cash_idx ON zly_returns(cash_session_id);
CREATE TABLE IF NOT EXISTS zly_return_items (
  id BIGSERIAL PRIMARY KEY, return_id BIGINT NOT NULL REFERENCES zly_returns(id), sale_item_id BIGINT NOT NULL REFERENCES sale_items(id),
  quantity NUMERIC(14,3) NOT NULL CHECK(quantity>0), amount NUMERIC(12,2) NOT NULL CHECK(amount>=0), restock BOOLEAN NOT NULL, cost_reversal NUMERIC(12,2) CHECK(cost_reversal>=0), UNIQUE(return_id,sale_item_id)
);
CREATE INDEX IF NOT EXISTS zly_return_item_sale_idx ON zly_return_items(sale_item_id);
CREATE TABLE IF NOT EXISTS zly_return_payments (
  id BIGSERIAL PRIMARY KEY, return_id BIGINT NOT NULL REFERENCES zly_returns(id), payment_method VARCHAR(30) NOT NULL CHECK(payment_method IN ('CASH','CARD','YAPE','PLIN','BANK_TRANSFER','OTHER')), amount NUMERIC(12,2) NOT NULL CHECK(amount>0), UNIQUE(return_id,payment_method)
);
CREATE TABLE IF NOT EXISTS zly_audit (
  id BIGSERIAL PRIMARY KEY, user_id BIGINT REFERENCES users(id), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), action VARCHAR(50) NOT NULL, entity VARCHAR(40) NOT NULL, entity_id BIGINT, detail VARCHAR(500)
);
CREATE INDEX IF NOT EXISTS zly_audit_date_idx ON zly_audit(id DESC);
-- Si el esquema inicial tiene un CHECK de roles, conservarlo y ampliarlo de forma explicita.
DO $$ DECLARE c record; BEGIN
 FOR c IN SELECT conname FROM pg_constraint WHERE conrelid='users'::regclass AND contype='c' AND conkey=ARRAY[(SELECT attnum FROM pg_attribute WHERE attrelid='users'::regclass AND attname='role')]::smallint[] LOOP
  -- No eliminar restricciones ajenas a la enumeracion de roles.
  IF pg_get_constraintdef((SELECT oid FROM pg_constraint WHERE conrelid='users'::regclass AND conname=c.conname)) ~* 'ADMIN' AND pg_get_constraintdef((SELECT oid FROM pg_constraint WHERE conrelid='users'::regclass AND conname=c.conname)) ~* 'SELLER' THEN
    EXECUTE format('ALTER TABLE users DROP CONSTRAINT %I',c.conname);
  END IF;
 END LOOP;
END $$;
-- Restriccion de roles de esta version.
ALTER TABLE users DROP CONSTRAINT IF EXISTS zly_users_role_check;
ALTER TABLE users ADD CONSTRAINT zly_users_role_check CHECK(role IN ('ADMIN','SELLER','WAREHOUSE'));
COMMIT;
