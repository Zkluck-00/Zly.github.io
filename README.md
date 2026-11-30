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
├── database/      Script de esquema PostgreSQL para Neon
├── render.yaml    Blueprint de Render
└── README.md
```

## Requisitos locales

- Java 21 y Maven 3.6.3 o posterior.
- Node.js 22 LTS y npm.
- Una base PostgreSQL. Puedes usar Neon o instalar PostgreSQL localmente.

## 1. Crear la base en Neon

1. Crea un proyecto y una base de datos en Neon.
2. Si es una base nueva, ejecuta `database/01_schema.sql`. Si ya tienes desplegada la versión anterior de Zly, ejecuta solamente `database/02_migrate_seller_access_and_sales_payment.sql` antes de desplegar esta versión; no vuelvas a crear el esquema.
3. En **Connect**, usa **Parameters only** y guarda estos valores: host, puerto, nombre de base, usuario y contraseña. Zly construye la dirección JDBC con estos parámetros; no se requiere pegar una cadena de conexión completa.
4. Para Neon usa `DB_SSLMODE=require`. Conserva usuario y contraseña como secretos.

El backend usa `ddl-auto=validate`: comprueba que el esquema exista y coincida con las entidades, pero no crea ni altera tablas al arrancar. Si actualizas el esquema en futuras versiones, agrega una migración SQL y ejecútala antes del despliegue.

## 2. Ejecutar el backend local

Desde la carpeta del proyecto, completa los parámetros de Neon en tu terminal. No subas contraseñas ni secretos a GitHub.

### Linux / macOS

```bash
cd backend
export DB_HOST='host-de-neon'
export DB_PORT='5432'
export DB_NAME='nombre-de-base'
export DB_USERNAME='usuario-neon'
export DB_PASSWORD='contraseña-neon'
export DB_SSLMODE='require'
export JWT_SECRET='escribe-aqui-un-secreto-aleatorio-de-al-menos-32-caracteres'
export CORS_ALLOWED_ORIGINS='http://localhost:4200'
export ADMIN_INITIAL_NAME='Administrador'
export ADMIN_INITIAL_EMAIL='admin@zly.local'
export ADMIN_INITIAL_PASSWORD='elige-una-clave-segura-de-10-caracteres-o-mas'
mvn spring-boot:run
```

La primera vez que inicia, si `ADMIN_INITIAL_EMAIL` no existe, el backend crea el usuario Admin con esas variables. Si dejas las variables vacías, el servidor no crea una cuenta inicial. Cambia la contraseña antes de publicar el servicio.

### Windows PowerShell

```powershell
cd backend
$env:DB_HOST='host-de-neon'
$env:DB_PORT='5432'
$env:DB_NAME='nombre-de-base'
$env:DB_USERNAME='usuario-neon'
$env:DB_PASSWORD='contraseña-neon'
$env:DB_SSLMODE='require'
$env:JWT_SECRET='escribe-aqui-un-secreto-aleatorio-de-al-menos-32-caracteres'
$env:CORS_ALLOWED_ORIGINS='http://localhost:4200'
$env:ADMIN_INITIAL_EMAIL='admin@zly.local'
$env:ADMIN_INITIAL_PASSWORD='elige-una-clave-segura-de-10-caracteres-o-mas'
mvn spring-boot:run
```

La API local estará en `http://localhost:8080`; el chequeo de salud está en `/actuator/health`.

## 3. Ejecutar el frontend local

En otra terminal:

```bash
cd frontend
npm install
npm start
```

Angular estará en `http://localhost:4200`. El script genera `public/zly-config.json` con la API local por defecto. Para usar otra API durante una compilación local:

```bash
NG_APP_API_URL='https://tu-api.onrender.com/api' NG_APP_CURRENCY='PEN' npm run build
```

La URL debe incluir `/api`. La moneda inicial es PEN (sol peruano). Si tu negocio usa otra, define `NG_APP_CURRENCY` (código ISO 4217 de tres letras, por ejemplo `USD`) en Vercel antes de desplegar; para local, anteponla al comando `npm run build`.

## 4. Subir el proyecto a GitHub

Desde la raíz de `Zly`, crea un repositorio vacío en GitHub y luego ejecuta:

```bash
git init
git add .
git commit -m "feat: primera versión de Zly"
git branch -M main
git remote add origin https://github.com/TU-USUARIO/zly-ferreteria.git
git push -u origin main
```

Cambia la URL del remoto por la de tu repositorio. El `.gitignore` excluye archivos `.env`, dependencias instaladas y compilaciones.

## 5. Desplegar el backend en Render

### Opción recomendada: Blueprint desde `render.yaml`

1. Sube esta carpeta `Zly` a un repositorio GitHub.
2. En Render crea un **Blueprint** y conecta el repositorio. Render lee `render.yaml`.
3. Completa los campos privados que el Blueprint solicite:
   - `DB_HOST`: host exacto de Neon.
   - `DB_PORT`: `5432`.
   - `DB_NAME`: nombre de tu base.
   - `DB_USERNAME` y `DB_PASSWORD`: credenciales de Neon.
   - `DB_SSLMODE`: `require`.
   - `JWT_SECRET`: texto aleatorio de al menos 32 caracteres.
   - `ADMIN_INITIAL_EMAIL` y `ADMIN_INITIAL_PASSWORD`: credenciales iniciales del Admin.
   - `CORS_ALLOWED_ORIGINS`: URL de producción de Vercel, por ejemplo `https://zly-tienda.vercel.app` (sin barra final).
4. Crea/despliega el servicio. El health check es `/actuator/health`.

El servicio usa el Dockerfile en `backend/Dockerfile` y el contexto de construcción es la raíz del repositorio. Render compila con Maven dentro de Docker y arranca la API desde el contenedor; con este método no escribas un Build Command ni un Start Command propios. Si configuras el Web Service manualmente, selecciona **Docker**, `Dockerfile Path: backend/Dockerfile` y contexto `.`.

Comandos equivalentes para construir y ejecutar el contenedor localmente desde la raíz del repo:

```bash
docker build -f backend/Dockerfile -t zly-api .
docker run --rm -p 8080:8080 --env-file backend/.env zly-api
```

El archivo `backend/.env` es local; créalo con `cp backend/.env.example backend/.env`, completa sus valores y no lo subas al repositorio. El plan de Render y Neon pueden tener límites de uso o suspensión; revisa sus planes antes de una operación comercial continua.

## 6. Desplegar el frontend en Vercel

1. Importa el repositorio en Vercel y establece **Root Directory** como `frontend`.
2. En variables de entorno del proyecto define `NG_APP_API_URL` con la URL pública de Render más `/api`, por ejemplo `https://zly-api.onrender.com/api`. La URL se incorpora al archivo de configuración durante el build. Define también `NG_APP_CURRENCY` si no usarás MXN.
3. La configuración incluida establece los comandos y carpeta de salida:
   - Install: `npm install`
   - Build: `npm run build`
   - Output: `dist/zly/browser`
4. Despliega el proyecto. Si usas una URL de preview de Vercel, añade también esa URL exacta a `CORS_ALLOWED_ORIGINS` en Render y vuelve a desplegar el backend.

Desde la CLI, después de instalar Node y npm:

```bash
cd frontend
npm install
npm install --global vercel
vercel login
vercel
vercel --prod
```

Al cambiar `NG_APP_API_URL`, genera un nuevo build y despliegue para que la configuración quede incluida.

## Endpoints REST

| Método | Ruta | Acceso | Función |
|---|---|---|---|
| `POST` | `/api/auth/login` | Público | Iniciar sesión y obtener JWT |
| `GET` | `/api/auth/me` | Admin/Vendedor | Consultar usuario autenticado |
| `GET` | `/api/dashboard` | Admin/Vendedor | Resumen; el vendedor ve sus cifras |
| `GET` | `/api/products` | Admin/Vendedor | Catálogo (admin puede solicitar inactivos) |
| `POST` / `PUT` / `DELETE` | `/api/products` | Admin | Crear, editar y desactivar productos |
| `GET` / `POST` | `/api/sales` | Admin/Vendedor | Consultar ventas / registrar venta con documento y método de pago |
| `GET` / `POST` | `/api/users` | Admin | Listar vendedores / crear vendedor |
| `PUT` | `/api/users/{id}` | Admin | Editar nombre, correo y contraseña opcional |
| `PATCH` | `/api/users/{id}/enabled` | Admin | Habilitar o deshabilitar vendedor |

La API devuelve errores JSON con código y, para validaciones, errores por campo.

## Temas del temario aplicados

- Angular: componentes standalone, rutas y guards, comunicación HTTP por servicios, Sass, formularios reactivos y validación.
- API REST: controladores, DTOs, validaciones, errores HTTP y JSON.
- Seguridad: login, JWT, BCrypt, interceptor, guards de rutas y autorización en el servidor.
- Persistencia: PostgreSQL con JPA, relaciones, consultas, transacciones y script SQL de Neon.
- Integración y despliegue: CORS, Docker, GitHub, Render y Vercel.

## Notas de seguridad y alcance

- No publiques secretos ni archivos `.env` en GitHub. Guarda las credenciales como variables protegidas en Render.
- El alta inicial crea un administrador solo cuando se configuran `ADMIN_INITIAL_EMAIL` y `ADMIN_INITIAL_PASSWORD`. El administrador crea las cuentas de vendedor desde la pantalla **Vendedores**.
- Esta entrega es una base de proyecto lista para configurar y desplegar. Antes de utilizarla con datos reales, define moneda, impuestos, folios fiscales, respaldos, política de contraseñas, recuperación de acceso y manejo de devoluciones según tu negocio.

## Documentación oficial consultada

- [Requisitos de Spring Boot 3.5](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [Compatibilidad Angular y Node.js](https://angular.dev/reference/versions)
- [Conectar desde cualquier app con Neon](https://neon.tech/docs/connect/connect-from-any-app)
- [Docker en Render](https://render.com/docs/docker) y [Blueprints](https://render.com/docs/blueprint-spec)
- [Configurar builds de Vercel](https://vercel.com/docs/builds/configure-a-build)
