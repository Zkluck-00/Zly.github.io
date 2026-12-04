# Zly · Sistema de ventas para ferretería

Proyecto de aprendizaje full stack con Angular, Spring Boot, PostgreSQL/Neon y despliegue en Vercel + Render. Incluye control de acceso por roles, inventario, punto de venta, historial y administración de vendedores.

## Funcionalidades

- **Admin:** administra productos y existencias, consulta ventas, revisa el resumen, crea cuentas de vendedores, edita sus datos de acceso y habilita o deshabilita cuentas.
- **Vendedor:** consulta el catálogo, registra ventas y consulta su propio historial y resumen.
- **Ventas seguras:** el backend vuelve a comprobar el stock, toma el precio vigente desde la base de datos y descuenta existencias dentro de una transacción. Registra DNI/RUC opcional y método de pago (efectivo, Yape, Plin, tarjeta, transferencia u otro), con confirmación manual de cobro.
- **Validación:** formularios reactivos y validaciones visibles en Angular; Bean Validation y restricciones SQL en Spring/PostgreSQL.
- **Autenticación:** inicio de sesión con token JWT, contraseñas BCrypt y autorización por rol.
- **Interfaz:** Angular standalone, rutas, guards, interceptor HTTP, comunicación entre componentes por servicios, formularios reactivos y estilos Sass.

## Estructura

```text
Zly/
├── backend/       API REST Spring Boot y Dockerfile
├── frontend/      Aplicación Angular y configuración de Vercel
