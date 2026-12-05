# Zly · Sistema de ventas para ferretería

Proyecto de aprendizaje full stack con Angular, Spring Boot, PostgreSQL/Neon y despliegue en Vercel + Render. Incluye control de acceso por roles, inventario, punto de venta, historial y administración de vendedores.

## Funcionalidades

- **Admin:** administra productos y existencias, consulta ventas, revisa el resumen, crea cuentas de vendedores, edita sus datos de acceso y habilita o deshabilita cuentas.
- **Vendedor:** consulta el catálogo, registra ventas y consulta su propio historial y resumen.
- **Ventas seguras:** el backend vuelve a comprobar el stock, toma el precio vigente desde la base de datos y descuenta existencias dentro de una transacción. Registra DNI/RUC opcional y permite dividir el pago entre hasta seis métodos (efectivo, Yape, Plin, tarjeta, transferencia u otro), validando que los importes sumen exactamente el total.
- **Comprobante:** el historial permite abrir e imprimir un comprobante con artículos, cliente, total y desglose de pagos.
- **Dashboard:** resumen de inventario e ingresos, actividad de ventas de los últimos siete días y ventas recientes.
- **Validación:** formularios reactivos y validaciones visibles en Angular; Bean Validation y restricciones SQL en Spring/PostgreSQL.
- **Autenticación:** inicio de sesión con token JWT, contraseñas BCrypt y autorización por rol.
- **Interfaz:** Angular standalone, rutas, guards, interceptor HTTP, comunicación entre componentes por servicios, formularios reactivos y estilos Sass.

## Estructura

```text
Zly/
├── backend/       API REST Spring Boot y Dockerfile
├── frontend/      Aplicación Angular y configuración de Vercel

## Actualizar una base de datos existente

Antes de desplegar esta versión del backend, ejecuta `database/03_split_payments.sql` una sola vez en la base PostgreSQL de Neon. La migración crea la tabla de pagos y conserva las ventas existentes copiando su método e importe actuales. Después del cambio, vuelve a desplegar el backend y publica el frontend.

El backend mantiene compatibilidad con clientes anteriores que envían un solo `paymentMethod`; ese método se registra como un pago por el total de la venta. El formulario actual envía una lista de pagos y exige que su suma coincida exactamente con el total calculado por el servidor.

## Desarrollo local

- Frontend: `cd frontend && npm install && npm run build`
- Backend: `cd backend && mvn package`

Configura las variables de entorno de PostgreSQL y las credenciales iniciales del administrador antes de iniciar Spring Boot.
