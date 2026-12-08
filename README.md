# Zly - Gestion comercial para ferreteria

Angular 20 + Spring Boot + PostgreSQL/Neon. Despliegue: Vercel y Render.

## Parche de sesion

[Correccion del cierre inesperado de sesion](docs/CORRECCION_SESION.md). Sobre Gestion Integral ya migrada, no requiere ejecutar SQL adicional.

## Nueva version: gestion integral

Conserva el comprobante profesional e incorpora caja, Kardex, POS avanzado, clientes, cotizaciones, proveedores, compras, devoluciones, reportes, configuracion, roles y auditoria.

**Esta version SI requiere cambios de base de datos y desplegar el backend y el frontend.** Para una base que ya tiene las migraciones 03 y 04, ejecutar solo `database/05_gestion_integral.sql`, primero en una rama aislada de Neon. No ejecutar sobre produccion sin respaldo y pruebas. El backend valida el esquema y exige JWT_SECRET seguro.

- [Guia de actualizacion, configuracion, decisiones y pruebas](docs/GESTION_INTEGRAL.md)
- `database/05_preflight.sql` - revision previa (solo lectura).
- `database/05_gestion_integral.sql` - migracion incremental.
- `database/05_verificacion.sql` - conciliaciones posteriores (solo lectura).
- `backend/` - API Java 21.
- `frontend/` - interfaz Angular.

## Desarrollo

Backend: `cd backend && mvn test package`. Frontend: `cd frontend && npm ci && npm run test:receipt && npm run test:business && npm run build`.

## Comprobantes y limites

[Guia de la version anterior del comprobante](docs/COMPROBANTE_PROFESIONAL.md) y [ejemplos historicos](docs/ejemplos/). La indicacion de no ejecutar SQL en esa guia solo corresponde a la entrega anterior. Los comprobantes son internos, no documentos electronicos SUNAT. No se integra consulta externa RENIEC ni pasarelas.

Se realizaron pruebas aisladas de reglas, exportadores y revision estatica. La compilacion y validacion integral con dependencias reales y PostgreSQL quedan pendientes en un entorno de prueba. Consulta la guia antes de actualizar tu negocio.
