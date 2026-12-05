-- Zly: pagos divididos. Ejecutar una sola vez en la base PostgreSQL antes de desplegar
-- el backend actualizado. La migración conserva método e importe de ventas anteriores.
BEGIN;

CREATE TABLE IF NOT EXISTS sale_payments (
    id BIGSERIAL PRIMARY KEY,
    sale_id BIGINT NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
    payment_method VARCHAR(30) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    CONSTRAINT sale_payments_method_check CHECK (payment_method IN ('CASH','CARD','YAPE','PLIN','BANK_TRANSFER','OTHER'))
);

CREATE INDEX IF NOT EXISTS idx_sale_payments_sale_id ON sale_payments(sale_id);

INSERT INTO sale_payments (sale_id, payment_method, amount)
SELECT s.id, s.payment_method, s.total
FROM sales s
WHERE NOT EXISTS (SELECT 1 FROM sale_payments sp WHERE sp.sale_id = s.id);

COMMIT;
