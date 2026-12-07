# Zly · Sistema de ventas para ferretería

Aplicación full stack con Angular, Spring Boot, PostgreSQL/Neon y despliegue en Vercel y Render.

## Actualización: comprobante profesional

Esta entrega agrega la vista previa dentro de Zly, descarga directa en PDF, A4 y ticket térmico de 80 mm, folio de seis dígitos como mínimo, total en letras y datos comerciales configurables. **No requiere migraciones en Neon ni cambios en el backend de Render.** Consulta [la guía de instalación, configuración y pruebas](docs/COMPROBANTE_PROFESIONAL.md) y los [ejemplos PDF](docs/ejemplos/).

## Funcionalidades

- **Administración:** dashboard con ventas e ingresos del día y del mes, ticket promedio, catálogo, alertas de stock, historial de ventas, usuarios y actividad reciente.
- **Punto de venta:** búsqueda de productos, carrito, datos opcionales del cliente y pagos combinados de hasta seis métodos.
- **Alta rápida de productos:** disponible en el Punto de Venta; incluye sugerencia de SKU, unidad, marca, precio de compra, stock mínimo, código de barras y proveedor.
- **SKU:** sugerencia secuencial en el backend, normalización y comprobación de duplicados; la base de datos mantiene la restricción de unicidad.
- **Ventas seguras:** el backend vuelve a comprobar stock y precios y registra la venta dentro de una transacción. La suma de pagos debe coincidir exactamente con el total.
- **Comprobante interno:** vista previa A4 y 80 mm, descarga directa en PDF, impresión, folio correlativo derivado de la venta y total en letras. Está identificado como representación interna, no como comprobante electrónico autorizado.
- **Validación:** DNI de 8 dígitos, RUC de 11, campos obligatorios, importes y existencias validados en la interfaz y en Spring Boot.
- **Acceso:** autenticación JWT, contraseñas BCrypt y roles ADMIN/SELLER.

## Estructura

```text
Zly/
├── backend/       API REST Spring Boot
├── frontend/      Aplicación Angular
└── database/      Migraciones PostgreSQL
```

## Actualizar una base existente en Neon (migraciones anteriores)

Para la actualización del comprobante no ejecutes SQL. Solo si tu base aún no tiene aplicadas las migraciones anteriores, ejecuta en el editor SQL de Neon, en este orden y una sola vez:

1. `database/03_split_payments.sql` — crea el desglose de pagos y conserva el método e importe de ventas anteriores.
2. `database/04_product_details_and_sku.sql` — agrega los campos comerciales, la secuencia de SKU y las restricciones correspondientes.

Después, vuelve a desplegar el backend en Render y el frontend en Vercel. El backend usa `spring.jpa.hibernate.ddl-auto=validate`, por lo que debe aplicarse la migración antes de desplegar el código nuevo.

## Desarrollo local

- Frontend: `cd frontend && npm install && npm run build`
- Backend: `cd backend && mvn package`

Configura las variables de entorno de PostgreSQL, JWT y la cuenta inicial de administrador antes de iniciar Spring Boot.

## RENIEC y emisión tributaria

El formulario valida el DNI/RUC y permite ingresar los datos manualmente. La consulta oficial de RENIEC para empresas requiere solicitar acceso; la información oficial consultada indica una tarifa por consulta, así que no se conectó una API gratuita no autorizada. Configura un proveedor aprobado antes de integrar una consulta en vivo.

El comprobante imprimible es interno. Para emitir una boleta electrónica con validez tributaria, Zly debe incorporarse al sistema de emisión electrónica de SUNAT y cumplir sus condiciones técnicas y tributarias.
