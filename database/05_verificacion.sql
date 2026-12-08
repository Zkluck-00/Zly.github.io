-- Solo lectura. Ejecutar despues de la migracion y de las pruebas en una rama aislada.
SELECT 'users' AS tabla,count(*) AS registros FROM users UNION ALL
SELECT 'products',count(*) FROM products UNION ALL SELECT 'sales',count(*) FROM sales UNION ALL
SELECT 'sale_items',count(*) FROM sale_items UNION ALL SELECT 'sale_payments',count(*) FROM sale_payments;
-- Deben quedar vacios los siguientes resultados de inconsistencias.
SELECT p.id,p.sku,p.stock,coalesce(sum(i.quantity),0) kardex FROM products p
LEFT JOIN zly_inventory i ON i.product_id=p.id GROUP BY p.id,p.sku,p.stock
HAVING count(i.id)=0 OR p.stock<>coalesce(sum(i.quantity),0);
SELECT s.id,s.total,coalesce(sum(sp.amount),0) AS pagos FROM sales s LEFT JOIN sale_payments sp ON sp.sale_id=s.id
GROUP BY s.id,s.total HAVING s.total<>coalesce(sum(sp.amount),0);
SELECT s.id,s.refunded_total,coalesce(sum(r.total),0) AS devoluciones FROM sales s LEFT JOIN zly_returns r ON r.sale_id=s.id
GROUP BY s.id,s.refunded_total HAVING s.refunded_total<>coalesce(sum(r.total),0);
SELECT r.id,r.total,coalesce(sum(rp.amount),0) AS reembolso FROM zly_returns r LEFT JOIN zly_return_payments rp ON rp.return_id=r.id
GROUP BY r.id,r.total HAVING r.total<>coalesce(sum(rp.amount),0);
SELECT user_id,count(*) FROM zly_cash_sessions WHERE closed_at IS NULL GROUP BY user_id HAVING count(*)>1;
SELECT si.id,si.quantity,coalesce(sum(ri.quantity),0) AS devuelto FROM sale_items si LEFT JOIN zly_return_items ri ON ri.sale_item_id=si.id
GROUP BY si.id,si.quantity HAVING sum(ri.quantity)>si.quantity;
-- Indicador informativo: ventas con costo historico no registrado.
SELECT count(DISTINCT sale_id) AS ventas_con_costo_desconocido FROM sale_items WHERE cost_snapshot IS NULL;
