# Actualización del comprobante profesional

**No se requiere ninguna migración SQL en Neon para esta entrega.**

El comprobante utiliza el ID, los datos del cliente, los artículos y los pagos que el API ya devuelve. Las tablas de PostgreSQL y el backend Java no han cambiado. Los archivos `03_split_payments.sql` y `04_product_details_and_sku.sql` son los originales y se conservan sin modificaciones. No los vuelvas a ejecutar si ya están aplicados.

Los datos comerciales opcionales se configuran en las variables públicas del frontend. Consulta `../docs/COMPROBANTE_PROFESIONAL.md`.
