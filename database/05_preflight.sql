-- Solo lectura. Ejecutar primero en la rama de prueba de Neon.
SELECT current_database(), current_schema(), version();
SELECT table_name,column_name,data_type,numeric_precision,numeric_scale
FROM information_schema.columns WHERE table_schema=current_schema()
AND table_name IN ('users','products','sales','sale_items','sale_payments')
ORDER BY table_name,ordinal_position;
SELECT conrelid::regclass AS tabla,conname,pg_get_constraintdef(oid) AS definicion
FROM pg_constraint WHERE conrelid IN ('users'::regclass,'products'::regclass,'sales'::regclass,'sale_items'::regclass,'sale_payments'::regclass)
ORDER BY tabla,conname;
SELECT 'users' AS tabla,count(*) AS registros FROM users UNION ALL
SELECT 'products',count(*) FROM products UNION ALL SELECT 'sales',count(*) FROM sales UNION ALL
SELECT 'sale_items',count(*) FROM sale_items UNION ALL SELECT 'sale_payments',count(*) FROM sale_payments;
SELECT role,count(*) FROM users GROUP BY role;
SELECT id,stock,minimum_stock FROM products WHERE stock<0 OR minimum_stock<0;
