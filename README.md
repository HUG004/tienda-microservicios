# TechStore — Arquitectura de Microservicios Multi-Stack

Plataforma de comercio electrónico desarrollada mediante una arquitectura de microservicios políglota, con comunicación a través de APIs REST, autenticación mediante JWT, persistencia en PostgreSQL y MongoDB, frontend Angular y despliegue mediante Docker Compose y Kubernetes.

## 1. Información del proyecto

| Información | Descripción |
|---|---|
| Carrera | Ingeniería en Sistemas Computacionales |
| Asignatura | Tópicos Avanzados de Programación Web |
| Proyecto | Arquitectura de Microservicios Multi-Stack |


## 2. Descripción general

TechStore es una plataforma de comercio electrónico que permite a los usuarios registrarse, iniciar sesión, consultar productos, verificar existencias, administrar un carrito de compras, realizar pedidos, simular pagos, consultar envíos y publicar reseñas.

El sistema está dividido en ocho microservicios independientes, desarrollados utilizando diferentes lenguajes de programación y tecnologías, demostrando la interoperabilidad entre aplicaciones mediante contratos de comunicación REST y estructuras JSON.

Cada microservicio tiene una responsabilidad específica y administra sus propios datos, evitando el acceso directo a las bases de datos pertenecientes a otros servicios.

La aplicación cuenta con dos alternativas de despliegue:

- Docker Compose, para desarrollo, integración y ejecución local.
- Kubernetes, para orquestación, administración de réplicas, recuperación de contenedores y gestión de recursos.

## 3. Objetivos

### Objetivo general

Implementar una plataforma de comercio electrónico mediante una arquitectura de microservicios Multi-Stack, integrando diferentes tecnologías de desarrollo, mecanismos de seguridad, persistencia de datos y herramientas de orquestación de contenedores.

### Objetivos específicos

- Implementar ocho microservicios independientes.
- Establecer contratos de comunicación mediante APIs REST.
- Integrar diferentes lenguajes y frameworks de programación.
- Implementar autenticación y autorización mediante JWT.
- Utilizar PostgreSQL y MongoDB como motores de persistencia.
- Desarrollar una interfaz web mediante Angular.
- Implementar mecanismos de idempotencia y recuperación de operaciones.
- Contenerizar los componentes mediante Docker.
- Automatizar el despliegue mediante Docker Compose.
- Implementar la orquestación de contenedores mediante Kubernetes.
- Demostrar escalabilidad horizontal y recuperación automática de Pods.

## 4. Arquitectura del sistema

La arquitectura está compuesta por un frontend, ocho microservicios y dos motores de bases de datos.

| Componente | Tecnología | Puerto | Base de datos | Responsabilidad |
|---|---|---:|---|---|
| frontend | Angular / Nginx | 4200 | — | Interfaz web y proxy inverso |
| api-usuarios | PHP | 8001 | PostgreSQL | Registro, autenticación y perfiles |
| api-productos | PHP | 8002 | PostgreSQL | Catálogo y categorías |
| api-envios | Python / FastAPI | 8003 | PostgreSQL | Cotizaciones, guías y rastreo |
| api-inventario | Go / Gin | 8004 | PostgreSQL | Existencias y reservas |
| api-carrito | Node.js / Express | 8005 | PostgreSQL | Administración del carrito |
| api-pedidos | PHP | 8006 | PostgreSQL | Pedidos y coordinación del checkout |
| api-pagos | Java / Spring Boot | 8007 | PostgreSQL | Simulación de pagos y comprobantes |
| api-resenas | Python / FastAPI | 8008 | MongoDB | Reseñas y calificaciones |

### 4.1. Comunicación entre componentes

El navegador interactúa con la aplicación Angular. Nginx funciona como proxy inverso y dirige las solicitudes hacia los microservicios correspondientes.

La comunicación interna se realiza mediante HTTP, utilizando nombres de servicios dentro de la red de Docker Compose o del namespace de Kubernetes.

El navegador no necesita conocer las direcciones internas de los microservicios.

### 4.2. Diagrama de arquitectura

```mermaid
flowchart TD
    U[Usuario] --> F[Angular + Nginx]

    F --> US[API Usuarios]
    F --> PR[API Productos]
    F --> EN[API Envios]
    F --> IN[API Inventario]
    F --> CA[API Carrito]
    F --> PE[API Pedidos]
    F --> PA[API Pagos]
    F --> RE[API Resenas]

    PE --> PR
    PE --> CA
    PE --> IN
    PE --> EN
    PE --> PA

    CA --> PR
    CA --> IN
    IN --> PR
    PA --> PE
    EN --> PE
    RE --> PR

    US --> PG[(PostgreSQL)]
    PR --> PG
    EN --> PG
    IN --> PG
    CA --> PG
    PE --> PG
    PA --> PG
    RE --> MG[(MongoDB)]
```

Las conexiones representan dependencias de comunicación. Los siete microservicios que utilizan PostgreSQL cuentan con bases de datos lógicas independientes.

## 5. Tecnologías utilizadas

### Backend

- PHP.
- Python y FastAPI.
- Go y Gin.
- Node.js y Express.
- Java y Spring Boot.
- APIs REST.
- JSON.
- JWT con firmas RS256.

### Frontend

- Angular.
- TypeScript.
- HTML.
- CSS.
- Nginx.

### Bases de datos

- PostgreSQL 16.
- MongoDB 8.

### Infraestructura y herramientas

- Docker.
- Docker Compose.
- Kubernetes.
- kubectl.
- Git.
- GitHub.
- WSL2.
- Ubuntu.
- Bash.

## 6. Estructura del repositorio

```text
tienda-microservicios/
├── api-usuarios/
├── api-productos/
├── api-envios/
├── api-inventario/
├── api-carrito/
├── api-pedidos/
├── api-pagos/
├── api-resenas/
├── frontend-tienda/
├── database/
│   ├── postgres/
│   └── mongodb/
├── documentacion/
│   └── arquitectura/
│       ├── ARQUITECTURA.md
│       ├── BASES_DE_DATOS.md
│       ├── CONTRATOS_API.md
│       ├── AUTENTICACION.md
│       └── FLUJO_COMPRA.md
├── kubernetes/
│   ├── configmaps/
│   ├── deployments/
│   ├── services/
│   ├── jobs/
│   └── scripts/
├── scripts/
│   ├── desplegar-compose.sh
│   ├── migrar-bases-datos.sh
│   └── verificar-servicios.sh
├── .env.example
├── .gitignore
├── .gitattributes
├── docker-compose.yml
└── README.md
```

Cada microservicio cuenta con su código fuente, dependencias, configuración y Dockerfile correspondiente.

Los archivos de configuración privada y las claves criptográficas se generan localmente y no se incluyen en el repositorio.

## 7. Descripción de los microservicios

### 7.1. API Usuarios

Microservicio desarrollado en PHP, responsable de la identidad y autenticación de los usuarios.

Funcionalidades:

- Registro de usuarios.
- Validación de credenciales.
- Almacenamiento seguro de contraseñas mediante hashing.
- Generación de tokens JWT.
- Consulta de perfiles.
- Administración de roles de cliente y administrador.
- Validación de permisos.

Es el único microservicio que necesita acceso a la clave privada utilizada para firmar los tokens JWT.

### 7.2. API Productos

Microservicio desarrollado en PHP, encargado de administrar el catálogo.

Funcionalidades:

- Consulta de productos.
- Consulta individual de productos.
- Búsqueda por nombre.
- Filtrado por categoría.
- Consulta de categorías.
- Registro de productos mediante permisos de administrador.
- Administración de precios y datos comerciales.

Los precios oficiales de los productos se consultan desde este microservicio durante las operaciones de compra.

### 7.3. API Envíos

Microservicio desarrollado en Python mediante FastAPI.

Funcionalidades:

- Cotización del costo de envío.
- Validación del código postal.
- Cálculo de tiempos estimados.
- Generación de guías de rastreo.
- Consulta del estado de un envío.
- Actualización del estado logístico.

Los estados contemplados incluyen:

- `preparando`
- `en_transito`
- `entregado`

La generación de guías contempla la recuperación de envíos existentes para evitar duplicaciones durante los reintentos del checkout.

### 7.4. API Inventario

Microservicio desarrollado en Go mediante Gin.

Funcionalidades:

- Consulta de existencias.
- Consulta de disponibilidad.
- Reserva temporal de productos.
- Protección de reservas durante el procesamiento de pagos.
- Confirmación de reservas.
- Liberación de reservas.
- Reabastecimiento de productos.

El inventario distingue entre stock total, stock reservado y stock disponible.

```text
Stock disponible = Stock total - Stock reservado
```

La reserva de productos permite controlar la disponibilidad antes de confirmar una compra.

El descuento definitivo se realiza después de que el pago ha sido aprobado.

### 7.5. API Carrito

Microservicio desarrollado en Node.js mediante Express.

Funcionalidades:

- Consulta del carrito de un usuario.
- Agregado de productos.
- Actualización de cantidades.
- Eliminación de productos.
- Vaciado del carrito.
- Cálculo de subtotales.
- Validación de disponibilidad mediante Inventario.
- Consulta de precios mediante Productos.

El carrito permanece almacenado en PostgreSQL, permitiendo conservar su contenido entre sesiones.

### 7.6. API Pedidos

Microservicio desarrollado en PHP, responsable de coordinar el proceso de compra.

Funcionalidades:

- Creación de pedidos.
- Consulta individual de pedidos.
- Consulta del historial del usuario.
- Administración de estados.
- Coordinación del checkout.
- Comunicación con los microservicios dependientes.
- Registro del progreso de las operaciones.
- Recuperación de operaciones incompletas.
- Control de idempotencia.

Pedidos actúa como orquestador de las operaciones necesarias para completar una compra.

Los estados principales de un pedido son:

- `pendiente`
- `pagado`
- `cancelado`
- `enviado`

El microservicio conserva el progreso de cada checkout para continuar operaciones pendientes sin repetir innecesariamente las operaciones previamente confirmadas.

### 7.7. API Pagos

Microservicio desarrollado en Java mediante Spring Boot.

Funcionalidades:

- Procesamiento de pagos simulados.
- Aprobación o rechazo de transacciones.
- Generación de referencias de pago.
- Consulta de comprobantes.
- Validación del monto y estado del pedido.
- Control de idempotencia.
- Validación de permisos para consultar comprobantes.

Los métodos de pago contemplados son:

- Tarjeta simulada.
- Transferencia simulada.

El sistema no procesa dinero real ni almacena información bancaria real.

### 7.8. API Reseñas

Microservicio desarrollado en Python mediante FastAPI, utilizando MongoDB.

Funcionalidades:

- Registro de reseñas.
- Consulta de reseñas por producto.
- Almacenamiento de comentarios.
- Calificaciones de uno a cinco.
- Cálculo del promedio de calificaciones.
- Consulta de promedios de múltiples productos.
- Validación de usuarios y productos.
- Control de reseñas duplicadas por usuario y producto.

## 8. Frontend Angular

La aplicación web se encuentra dentro de `frontend-tienda/`.

Angular proporciona la interfaz mediante la cual los usuarios interactúan con los diferentes microservicios.

### Funcionalidades

- Registro e inicio de sesión.
- Visualización del catálogo.
- Búsqueda de productos.
- Filtrado por categorías.
- Consulta del detalle de productos.
- Visualización de existencias.
- Administración del carrito.
- Cotización de envíos.
- Procesamiento de compras.
- Simulación de pagos aprobados y rechazados.
- Confirmación de pedidos.
- Consulta del historial.
- Rastreo de envíos.
- Publicación y consulta de reseñas.

### Comunicación con el backend

Las solicitudes del frontend utilizan rutas relativas bajo `/api`.

Nginx dirige las solicitudes hacia los microservicios correspondientes.

Este mecanismo permite utilizar el mismo frontend tanto en Docker Compose como en Kubernetes, sin depender de direcciones internas visibles desde el navegador.

### Recuperación del checkout

El frontend conserva temporalmente los datos necesarios para reintentar una compra pendiente mediante `sessionStorage`.

Cuando una operación no puede completarse, el usuario puede reintentar el checkout utilizando el mismo identificador de pedido y la misma clave de idempotencia.

## 9. Persistencia de datos

El proyecto utiliza una arquitectura de persistencia híbrida.

### 9.1. PostgreSQL

PostgreSQL administra los datos relacionales del sistema.

| Base de datos | Microservicio propietario |
|---|---|
| usuarios_db | Usuarios |
| productos_db | Productos |
| envios_db | Envíos |
| inventario_db | Inventario |
| carrito_db | Carrito |
| pedidos_db | Pedidos |
| pagos_db | Pagos |

Cada microservicio utiliza sus propias credenciales y permisos de acceso.

Aunque las bases de datos se encuentran dentro de una misma instancia de PostgreSQL, se mantienen separadas lógicamente.

No se realizan consultas directas entre las bases de datos de diferentes microservicios.

### 9.2. MongoDB

MongoDB administra las reseñas y calificaciones de productos mediante la base de datos `resenas_db`.

Los documentos almacenan información como:

- Identificador del producto.
- Identificador del usuario.
- Calificación.
- Comentario.
- Fecha de creación.

### 9.3. Inicialización y migraciones

Los scripts ubicados en `database/` inicializan los motores de bases de datos y sus configuraciones.

Las migraciones específicas se encuentran dentro de los microservicios correspondientes.

Docker Compose ejecuta las migraciones mediante scripts automatizados.

Kubernetes utiliza Jobs para ejecutar las migraciones antes del despliegue de las aplicaciones.

## 10. Contratos de las APIs

Los microservicios utilizan HTTP y JSON como mecanismos de comunicación.

Las respuestas exitosas utilizan una estructura común:

```json
{
  "mensaje": "Operacion realizada correctamente",
  "datos": {}
}
```

Las respuestas de error utilizan:

```json
{
  "error": {
    "codigo": "CODIGO_ERROR",
    "mensaje": "Descripcion del error"
  }
}
```

### Códigos HTTP utilizados

| Código | Significado |
|---|---|
| 200 | Operación exitosa |
| 201 | Recurso creado |
| 400 | Datos inválidos |
| 401 | Autenticación requerida o inválida |
| 403 | Acceso no autorizado |
| 404 | Recurso no encontrado |
| 409 | Conflicto con el estado del recurso |
| 500 | Error interno |
| 503 | Servicio temporalmente no disponible |

### Endpoints de Usuarios

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /api/usuarios/registro | Registrar usuario |
| POST | /api/usuarios/login | Iniciar sesión |
| GET | /api/usuarios/me | Consultar perfil autenticado |
| GET | /api/usuarios/{id} | Consultar usuario autorizado |

### Endpoints de Productos

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/productos | Consultar catálogo |
| GET | /api/productos/{id} | Consultar producto |
| GET | /api/productos/categorias | Consultar categorías |
| POST | /api/productos | Registrar producto |

### Endpoints de Envíos

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /api/envios/cotizar | Cotizar envío |
| POST | /api/envios/generar | Generar guía |
| GET | /api/envios/rastreo/{guia} | Rastrear envío |
| PATCH | /api/envios/{guia}/estado | Actualizar estado |

### Endpoints de Inventario

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/inventario/{producto_id} | Consultar existencias |
| POST | /api/inventario/reservar | Reservar productos |
| POST | /api/inventario/proteger-reserva | Proteger reserva durante el pago |
| POST | /api/inventario/confirmar | Confirmar reserva |
| POST | /api/inventario/liberar | Liberar reserva |
| POST | /api/inventario/reabastecer | Reabastecer productos |
| GET | /api/inventario/reservas/{pedido_id} | Consultar reserva |

### Endpoints de Carrito

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/carrito/{usuario_id} | Consultar carrito |
| POST | /api/carrito/{usuario_id}/agregar | Agregar producto |
| PATCH | /api/carrito/{usuario_id}/productos/{producto_id} | Actualizar cantidad |
| DELETE | /api/carrito/{usuario_id}/productos/{producto_id} | Eliminar producto |
| DELETE | /api/carrito/{usuario_id}/vaciar | Vaciar carrito |

### Endpoints de Pedidos

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /api/pedidos | Crear pedido |
| GET | /api/pedidos/{id} | Consultar pedido |
| GET | /api/pedidos/usuario/{usuario_id} | Consultar historial |
| PATCH | /api/pedidos/{id}/estado | Actualizar estado |
| POST | /api/pedidos/{id}/checkout | Procesar compra |

### Endpoints de Pagos

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /api/pagos/procesar | Procesar pago simulado |
| GET | /api/pagos/pedido/{pedido_id} | Consultar comprobante |

### Endpoints de Reseñas

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/resenas/producto/{producto_id} | Consultar reseñas |
| POST | /api/resenas | Registrar reseña |
| POST | /api/resenas/promedios | Consultar promedios |

La documentación detallada de parámetros, estructuras JSON, permisos y respuestas se encuentra en:

[Contratos de las APIs](documentacion/arquitectura/CONTRATOS_API.md)

## 11. Autenticación y seguridad

### 11.1. JSON Web Token

La autenticación se realiza mediante JWT utilizando el algoritmo RS256.

Usuarios firma los tokens utilizando una clave privada RSA.

Los microservicios que necesitan validar la identidad del usuario utilizan la clave pública correspondiente.

Los tokens incluyen información como:

- Identificador del usuario.
- Rol.
- Emisor.
- Audiencia.
- Fecha de emisión.
- Fecha de expiración.

El tiempo de vigencia configurado es de 3,600 segundos.

Las solicitudes autenticadas incluyen la cabecera:

```http
Authorization: Bearer TOKEN_JWT
```

### 11.2. Roles

El sistema contempla dos roles principales:

**Cliente**

Puede consultar productos, administrar su carrito, realizar compras, consultar sus pedidos y publicar reseñas.

**Administrador**

Puede realizar operaciones administrativas autorizadas, como registrar productos, reabastecer inventario y actualizar estados logísticos.

### 11.3. Comunicación interna

Las operaciones reservadas para la comunicación entre microservicios utilizan la cabecera:

```http
X-Internal-Token: TOKEN_INTERNO
```

El token interno se configura mediante variables de entorno y Kubernetes Secrets.

No debe incluirse dentro del código del frontend ni enviarse al navegador.

Nginx incorpora restricciones para impedir el acceso externo a determinadas operaciones internas.

### 11.4. Protección de información

El sistema contempla:

- Hashing de contraseñas.
- Validación de firmas JWT.
- Validación de expiración de tokens.
- Control de acceso por roles.
- Validación de propiedad de recursos.
- Credenciales independientes para las bases de datos.
- Validación de datos de entrada.
- Separación de claves públicas y privadas.
- Protección de operaciones internas.
- Exclusión de secretos del repositorio Git.

## 12. Flujo completo de compra

El proceso de compra es coordinado por API Pedidos.

### 12.1. Compra aprobada

1. El usuario inicia sesión.
2. Usuarios genera un token JWT.
3. El usuario consulta el catálogo.
4. Agrega productos al carrito.
5. Carrito verifica precios y disponibilidad.
6. El usuario proporciona su dirección y código postal.
7. Envíos calcula el costo de envío.
8. Pedidos valida los datos y crea una orden.
9. Inventario reserva los productos.
10. El frontend solicita el checkout utilizando una clave de idempotencia.
11. Pedidos protege la reserva durante el procesamiento del pago.
12. Pagos procesa y aprueba la transacción simulada.
13. Inventario confirma la reserva y descuenta las existencias.
14. Pedidos actualiza la orden al estado `pagado`.
15. Envíos genera una guía de rastreo.
16. Pedidos almacena la guía.
17. Carrito elimina los productos de la compra.
18. El frontend muestra la confirmación.

```mermaid
sequenceDiagram
    participant F as Frontend
    participant P as Pedidos
    participant C as Carrito
    participant PR as Productos
    participant I as Inventario
    participant E as Envios
    participant PA as Pagos

    F->>P: Crear pedido
    P->>C: Consultar carrito
    P->>PR: Consultar precios
    P->>E: Cotizar envio
    P->>I: Reservar productos
    P-->>F: Pedido pendiente

    F->>P: Checkout + Idempotency-Key
    P->>I: Proteger reserva
    P->>PA: Procesar pago
    PA-->>P: Pago aprobado
    P->>I: Confirmar reserva
    P->>P: Actualizar pedido a pagado
    P->>E: Generar guia
    E-->>P: Guia generada
    P->>C: Vaciar carrito
    P-->>F: Compra completada
```

### 12.2. Compra rechazada

Cuando el pago es rechazado:

1. Pagos registra el resultado rechazado.
2. Pedidos solicita la liberación de la reserva.
3. Inventario libera los productos reservados.
4. Pedidos cambia al estado `cancelado`.
5. El carrito conserva sus productos.
6. No se genera una guía de envío.

Este comportamiento evita descontar definitivamente productos correspondientes a compras rechazadas.

## 13. Idempotencia y recuperación de operaciones

La idempotencia permite que los reintentos de una operación no produzcan efectos duplicados.

Durante el checkout se utiliza la cabecera:

```http
Idempotency-Key: IDENTIFICADOR_UNICO
```

API Pedidos conserva información sobre el progreso de cada operación:

- Estado del checkout.
- Identificador y referencia del pago.
- Confirmación del inventario.
- Liberación de reservas.
- Generación del envío.
- Vaciado del carrito.
- Número de intentos.
- Último error.
- Fecha de finalización.

API Pagos también implementa mecanismos de idempotencia y restricciones en PostgreSQL para impedir múltiples pagos aprobados asociados al mismo pedido.

Si ocurre un fallo durante una compra, el sistema puede recuperar el progreso registrado y continuar con las operaciones pendientes mediante un reintento con la misma clave.

### Caso de recuperación comprobado

Durante las pruebas de integración se detectó una inconsistencia entre las validaciones de dirección de Pedidos y Envíos.

El pago había sido aprobado y el inventario confirmado, pero Envíos rechazaba la generación de la guía.

Se unificaron las validaciones de dirección entre Angular, Pedidos y Envíos, estableciendo una longitud de entre 5 y 500 caracteres.

Después de corregir manualmente la dirección del pedido de prueba, se reintentó la operación original.

El checkout finalizó conservando el identificador y la referencia del pago, generando la guía y completando el vaciado del carrito.

Este caso demuestra la recuperación del progreso de una operación distribuida sin necesidad de crear un nuevo pedido.

## 14. Requisitos previos

Para ejecutar el proyecto se recomienda:

- Git.
- Docker Desktop o Docker Engine con Docker Compose.
- Bash.
- OpenSSL.
- curl.
- Python 3 para utilidades de verificación.
- WSL2 con Ubuntu, en caso de utilizar Windows.

Para el despliegue mediante Kubernetes también se requiere:

- Kubernetes habilitado en Docker Desktop.
- kubectl instalado.
- Contexto `docker-desktop` disponible.
- Una StorageClass compatible con los volúmenes definidos en los manifiestos.

El entorno de desarrollo utilizado contempla Docker Desktop con integración WSL2.

Otros entornos de Kubernetes pueden requerir ajustes en las imágenes locales, almacenamiento y configuración DNS.

## 15. Configuración inicial

### 15.1. Clonar el repositorio

```bash
git clone https://github.com/HUG004/tienda-microservicios.git
cd tienda-microservicios
```

### 15.2. Configurar Git

```bash
git config core.autocrlf false
```

Esto permite reducir conflictos relacionados con los finales de línea al trabajar desde Windows y WSL.

### 15.3. Crear el archivo de variables de entorno

```bash
cp .env.example .env
```

Editar el archivo:

```bash
nano .env
```

Se deben configurar las contraseñas de PostgreSQL, las credenciales de los microservicios, las credenciales de MongoDB y el token interno.

Para generar valores aleatorios seguros se puede utilizar:

```bash
openssl rand -hex 32
```

Utilizar valores independientes para las diferentes credenciales.

Las variables de configuración incluyen:

| Variable o grupo | Responsabilidad |
|---|---|
| POSTGRES_USER | Usuario administrador de PostgreSQL |
| POSTGRES_PASSWORD | Contraseña de PostgreSQL |
| POSTGRES_PORT | Puerto local de PostgreSQL |
| USUARIOS_DB_* | Credenciales de Usuarios |
| PRODUCTOS_DB_* | Credenciales de Productos |
| ENVIOS_DB_* | Credenciales de Envíos |
| INVENTARIO_DB_* | Credenciales de Inventario |
| CARRITO_DB_* | Credenciales de Carrito |
| PEDIDOS_DB_* | Credenciales de Pedidos |
| PAGOS_DB_* | Credenciales de Pagos |
| MONGO_INITDB_ROOT_* | Credenciales administrativas de MongoDB |
| MONGO_APP_* | Credenciales de Reseñas |
| INTERNAL_API_TOKEN | Autorización interna |
| JWT_ISSUER | Emisor de tokens |
| JWT_AUDIENCE | Audiencia de tokens |
| JWT_TTL_SECONDS | Vigencia de tokens |

El archivo `.env.example` sirve como referencia de las variables requeridas.

### 15.4. Generar las claves RSA

```bash
mkdir -p secrets
```

Generar la clave privada:

```bash
openssl genpkey \
  -algorithm RSA \
  -out secrets/jwt_private.pem \
  -pkeyopt rsa_keygen_bits:2048
```

Generar la clave pública:

```bash
openssl rsa \
  -pubout \
  -in secrets/jwt_private.pem \
  -out secrets/jwt_public.pem
```

Verificar la existencia de los archivos:

```bash
ls -l secrets/
```

Las claves deben generarse únicamente cuando no existan. No deben regenerarse durante un despliegue normal, ya que los tokens firmados con las claves anteriores dejarían de ser válidos.

No subir los archivos `.env` ni las claves privadas a GitHub.

## 16. Despliegue mediante Docker Compose

Docker Compose permite construir y ejecutar todos los componentes mediante una configuración centralizada.

El despliegue contempla:

- Ocho contenedores de microservicios.
- Un contenedor del frontend.
- Un contenedor PostgreSQL.
- Un contenedor MongoDB.
- Una red interna denominada `red-tienda`.
- Volúmenes persistentes.

### 16.1. Verificar Docker

```bash
docker version
docker compose version
docker info
```

### 16.2. Ejecutar el despliegue automatizado

Desde la raíz del repositorio:

```bash
bash scripts/desplegar-compose.sh
```

El script realiza las siguientes operaciones:

1. Verifica los requisitos y archivos de configuración.
2. Valida Docker Compose.
3. Construye las imágenes.
4. Inicia PostgreSQL y MongoDB.
5. Espera la disponibilidad de las bases de datos.
6. Ejecuta las migraciones.
7. Inicia los microservicios.
8. Inicia el frontend.
9. Verifica la disponibilidad de los componentes.

### 16.3. Consultar los contenedores

```bash
docker compose ps
```

### 16.4. Acceder a la aplicación

Abrir en el navegador:

http://localhost:4200

### 16.5. Direcciones de los microservicios

| Servicio | Dirección local |
|---|---|
| Usuarios | http://localhost:8001 |
| Productos | http://localhost:8002 |
| Envíos | http://localhost:8003 |
| Inventario | http://localhost:8004 |
| Carrito | http://localhost:8005 |
| Pedidos | http://localhost:8006 |
| Pagos | http://localhost:8007 |
| Reseñas | http://localhost:8008 |
| Frontend | http://localhost:4200 |

### 16.6. Verificar los servicios

```bash
bash scripts/verificar-servicios.sh
```

Resultado esperado:

```text
Correctas: 17
Fallidas: 0
Total: 17
```

### 16.7. Consultar registros

Todos los servicios:

```bash
docker compose logs
```

Un microservicio específico:

```bash
docker compose logs -f api-pedidos
```

### 16.8. Actualizar un microservicio

Ejemplo para Pedidos:

```bash
docker compose build api-pedidos
docker compose up -d --no-deps api-pedidos
```

### 16.9. Detener la aplicación

```bash
docker compose down
```

Este comando detiene y elimina los contenedores y la red administrada por Compose, conservando los volúmenes persistentes.

No utilizar la opción `-v` si se desea conservar la información de las bases de datos.

## 17. Despliegue mediante Kubernetes

Kubernetes permite administrar los contenedores mediante recursos declarativos, proporcionando mecanismos de recuperación, escalabilidad y gestión de servicios.

Todos los recursos de la aplicación se organizan dentro del namespace `tienda`.

### 17.1. Recursos implementados

| Recurso | Responsabilidad |
|---|---|
| Namespace | Agrupación de recursos |
| Deployment | Administración de aplicaciones y réplicas |
| Pod | Ejecución de contenedores |
| Service | Comunicación estable entre componentes |
| ConfigMap | Configuración no confidencial |
| Secret | Configuración confidencial |
| StatefulSet | Administración de bases de datos |
| PersistentVolumeClaim | Almacenamiento persistente |
| Job | Ejecución de migraciones |

### 17.2. Verificar el clúster

Habilitar Kubernetes desde Docker Desktop.

Ejecutar:

```bash
kubectl config current-context
kubectl cluster-info
kubectl get nodes
```

El contexto utilizado por los scripts del proyecto es:

```text
docker-desktop
```

En caso necesario:

```bash
kubectl config use-context docker-desktop
```

### 17.3. Ejecutar el despliegue automatizado

Después de configurar `.env` y generar las claves RSA:

```bash
bash kubernetes/scripts/desplegar.sh
```

El script realiza:

1. Validación del contexto y disponibilidad del clúster.
2. Construcción de las imágenes Docker.
3. Creación del namespace.
4. Aplicación de ConfigMaps.
5. Generación de Secrets.
6. Configuración del almacenamiento persistente.
7. Creación de Services.
8. Despliegue de PostgreSQL y MongoDB.
9. Ejecución de Jobs de migración.
10. Despliegue de los ocho microservicios.
11. Despliegue del frontend.
12. Verificación de disponibilidad.

### 17.4. Consultar los recursos

```bash
kubectl get deployments -n tienda
kubectl get pods -n tienda
kubectl get services -n tienda
kubectl get statefulsets -n tienda
kubectl get pvc -n tienda
kubectl get jobs -n tienda
```

### 17.5. Acceder al frontend

Ejecutar en una terminal:

```bash
kubectl port-forward -n tienda svc/frontend 14200:4200
```

Mantener la terminal abierta.

Ingresar desde el navegador:

http://localhost:14200

### 17.6. Verificación automatizada

```bash
bash kubernetes/scripts/verificar.sh
```

Resultado esperado:

```text
Correctas: 17
Fallidas: 0
Total: 17
```

El script verifica los endpoints de salud y disponibilidad de los ocho microservicios y la respuesta HTTP del frontend.

Si existen procesos anteriores de `kubectl port-forward` utilizando los puertos locales 28001 a 28008, deben cerrarse antes de ejecutar la verificación.

### 17.7. Consultar registros

```bash
kubectl logs -n tienda deployment/api-pedidos
```

Seguimiento en tiempo real:

```bash
kubectl logs -f -n tienda deployment/api-pedidos
```

### 17.8. Consultar detalles de un recurso

```bash
kubectl describe deployment api-pedidos -n tienda
```

```bash
kubectl describe service api-pedidos -n tienda
```

### 17.9. Actualizar un microservicio

Después de modificar el código, actualizar la etiqueta de la imagen en Docker Compose y en los manifiestos correspondientes.

Construir la imagen:

```bash
docker compose build api-pedidos
```

Aplicar el manifiesto:

```bash
kubectl apply \
  -f kubernetes/deployments/pedidos-deployment.yaml
```

Esperar la actualización:

```bash
kubectl rollout status deployment/api-pedidos \
  -n tienda
```

### 17.10. Reiniciar una aplicación

```bash
kubectl rollout restart deployment/api-pedidos \
  -n tienda
```

```bash
kubectl rollout status deployment/api-pedidos \
  -n tienda
```

## 18. Escalabilidad horizontal

Kubernetes permite incrementar o disminuir la cantidad de réplicas de un microservicio de manera independiente.

Ejemplo de escalamiento de Productos:

```bash
kubectl scale deployment api-productos \
  --replicas=3 -n tienda
```

Consultar las réplicas:

```bash
kubectl get pods -n tienda -l app=api-productos
```

Consultar el Deployment:

```bash
kubectl get deployment api-productos -n tienda
```

El Service proporciona un punto de acceso estable hacia las réplicas disponibles.

Para regresar a la configuración original:

```bash
kubectl scale deployment api-productos \
  --replicas=1 -n tienda
```

El escalamiento implementado es manual mediante `kubectl scale`. No requiere modificar los demás microservicios.

## 19. Recuperación automática de Pods

Los Deployments mantienen la cantidad de réplicas definida para cada aplicación.

Si un Pod es eliminado, Kubernetes crea otro para recuperar el estado deseado.

Para observar este comportamiento:

```bash
kubectl get pods -n tienda -l app=api-productos
```

Seleccionar un Pod y eliminarlo:

```bash
kubectl delete pod NOMBRE_DEL_POD -n tienda
```

Observar la recuperación:

```bash
kubectl get pods -n tienda \
  -l app=api-productos -w
```

Kubernetes crea un nuevo Pod para sustituir al eliminado.

Este mecanismo permite recuperar instancias de aplicación sin ejecutar manualmente un nuevo contenedor.

## 20. Sondas de salud

Los microservicios proporcionan endpoints para verificar su funcionamiento.

### Health

```http
GET /health
```

Permite comprobar que el proceso del microservicio está activo.

### Ready

```http
GET /ready
```

Permite comprobar que el microservicio se encuentra preparado para recibir solicitudes.

Kubernetes utiliza tres tipos de sondas:

| Sonda | Función |
|---|---|
| startupProbe | Verificar que la aplicación terminó de iniciar |
| readinessProbe | Determinar si puede recibir tráfico |
| livenessProbe | Detectar si necesita reiniciarse |

Las sondas de disponibilidad ayudan a evitar que los Services dirijan tráfico hacia instancias que todavía no están preparadas.

## 21. Almacenamiento persistente

### Docker Compose

Se utilizan volúmenes para conservar la información de PostgreSQL y MongoDB independientemente del ciclo de vida de los contenedores.

### Kubernetes

Las bases de datos se ejecutan mediante StatefulSets.

El almacenamiento se administra mediante PersistentVolumeClaims:

| PVC | Capacidad |
|---|---|
| postgres-pvc | 5 Gi |
| mongodb-pvc | 5 Gi |

Los volúmenes se encuentran asociados a los motores de bases de datos y permiten conservar la información independientemente del ciclo de vida de los Pods.

Docker Compose y Kubernetes utilizan almacenamientos independientes. Por lo tanto, los usuarios, pedidos y demás registros creados en un entorno no se transfieren automáticamente al otro.

## 22. Ejemplos de uso de las APIs

Los siguientes ejemplos utilizan Docker Compose.

### Registrar un usuario

```bash
curl -X POST http://localhost:8001/api/usuarios/registro \
  -H "Content-Type: application/json" \
  -d '{
    "nombre": "Usuario de prueba",
    "correo": "demo@tienda.test",
    "contrasena": "DemoTienda2026!"
  }'
```

### Iniciar sesión

```bash
curl -X POST http://localhost:8001/api/usuarios/login \
  -H "Content-Type: application/json" \
  -d '{
    "correo": "demo@tienda.test",
    "contrasena": "DemoTienda2026!"
  }'
```

La respuesta incluye el token JWT y los datos del usuario.

### Consultar el catálogo

```bash
curl http://localhost:8002/api/productos
```

### Buscar productos

```bash
curl "http://localhost:8002/api/productos?buscar=teclado"
```

### Consultar categorías

```bash
curl http://localhost:8002/api/productos/categorias
```

### Consultar inventario

```bash
curl http://localhost:8004/api/inventario/1
```

### Consultar reseñas

```bash
curl http://localhost:8008/api/resenas/producto/1
```

### Consultar perfil autenticado

Asignar a la variable TOKEN el JWT obtenido durante el inicio de sesión.

```bash
curl http://localhost:8001/api/usuarios/me \
  -H "Authorization: Bearer $TOKEN"
```

Los ejemplos de credenciales son exclusivos para pruebas locales.

## 23. Pruebas y validación

Durante el desarrollo se realizaron pruebas individuales, de integración, seguridad y despliegue.

### Pruebas funcionales

- Registro e inicio de sesión.
- Validación de tokens JWT.
- Consulta de perfiles.
- Consulta y filtrado del catálogo.
- Consulta de existencias.
- Reserva y confirmación de inventario.
- Administración del carrito.
- Creación de pedidos.
- Procesamiento de pagos aprobados.
- Procesamiento de pagos rechazados.
- Generación y rastreo de envíos.
- Publicación y consulta de reseñas.
- Recuperación de operaciones de checkout.
- Validación de permisos y propiedad de recursos.

### Pruebas de infraestructura

- Construcción de imágenes Docker.
- Despliegue de contenedores.
- Ejecución de migraciones.
- Comunicación entre microservicios.
- Verificación de endpoints de salud.
- Despliegue mediante Kubernetes.
- Escalamiento horizontal manual.
- Recuperación automática de Pods.
- Actualización de Deployments.
- Aprovisionamiento de almacenamiento persistente.

### Resultados registrados

| Verificación | Resultado |
|---|---|
| Pruebas automatizadas de Usuarios | 18/18 |
| Pruebas automatizadas de Pedidos durante su desarrollo | 189/189 |
| Verificación HTTP de Docker Compose | 17/17 |
| Verificación HTTP de Kubernetes | 17/17 |
| Deployments de aplicaciones disponibles | 9/9 |
| Pods de aplicaciones y bases de datos activos | 11/11 |
| Jobs de migración completados | 7/7 |
| PVC asociados | 2/2 |

Las verificaciones HTTP comprueban la disponibilidad de los servicios. Las pruebas automatizadas y funcionales se realizaron durante diferentes etapas del desarrollo y no constituyen una certificación exhaustiva de todos los escenarios posibles.

## 24. Versiones de las imágenes

| Componente | Imagen |
|---|---|
| Usuarios | tienda/api-usuarios:1.0.0 |
| Productos | tienda/api-productos:1.0.1 |
| Envíos | tienda/api-envios:1.0.1 |
| Inventario | tienda/api-inventario:1.0.0 |
| Carrito | tienda/api-carrito:1.0.0 |
| Pedidos | tienda/api-pedidos:1.0.3 |
| Pagos | tienda/api-pagos:1.0.1 |
| Reseñas | tienda/api-resenas:1.0.0 |
| Frontend | tienda/frontend:1.0.4 |
| PostgreSQL | postgres:16 |
| MongoDB | mongo:8 |

Las imágenes de las aplicaciones se construyen localmente a partir de los Dockerfiles del repositorio.

## 25. Docker Compose frente a Kubernetes

| Característica | Docker Compose | Kubernetes |
|---|---|---|
| Configuración | docker-compose.yml | Manifiestos YAML |
| Unidad de ejecución | Contenedor | Pod |
| Comunicación | Red interna | Services y DNS |
| Persistencia | Volúmenes | PV y PVC |
| Escalabilidad | Configuración de réplicas con limitaciones | Deployments y réplicas |
| Recuperación | Políticas de reinicio | Reconciliación del estado deseado |
| Configuración | Variables de entorno | ConfigMaps |
| Información confidencial | Variables y archivos locales | Secrets |
| Migraciones | Scripts | Jobs |
| Acceso local | Publicación de puertos | Port-forward |
| Uso principal en el proyecto | Desarrollo e integración | Orquestación y administración |

Ambas alternativas utilizan los mismos componentes de aplicación y mantienen los contratos de comunicación establecidos.

## 26. Solución de problemas

### Docker no está disponible

```bash
docker info
```

Verificar que Docker Desktop esté iniciado y que la integración con WSL se encuentre habilitada.

### Kubernetes no está disponible

```bash
kubectl config current-context
kubectl get nodes
```

Verificar que Kubernetes esté habilitado y que el nodo aparezca como `Ready`.

### Un Pod no inicia correctamente

```bash
kubectl get pods -n tienda
kubectl describe pod NOMBRE_DEL_POD -n tienda
kubectl logs NOMBRE_DEL_POD -n tienda
```

### Puerto local ocupado

```bash
ss -ltnp
```

Identificar el proceso que utiliza el puerto antes de cerrarlo.

Para consultar los túneles de Kubernetes existentes:

```bash
ps -eo pid,args | grep '[k]ubectl port-forward'
```

### Error de autenticación

Comprobar:

- Que el usuario exista en el entorno utilizado.
- Que el correo y la contraseña sean correctos.
- Que el token no haya expirado.
- Que las claves RSA correspondan entre los microservicios.
- Que el proxy del frontend dirija correctamente las solicitudes.

### Checkout pendiente

No crear inmediatamente otro pedido.

Utilizar la opción de reintento del frontend para recuperar la operación original.

No eliminar el almacenamiento de sesión mientras exista una compra pendiente de recuperación.

### Error al conectar con las bases de datos

Revisar las variables de entorno, credenciales, Secrets y estado de las migraciones.

En Docker Compose:

```bash
docker compose ps
docker compose logs postgres
```

En Kubernetes:

```bash
kubectl get statefulsets -n tienda
kubectl get jobs -n tienda
kubectl logs postgres-0 -n tienda
```

## 27. Alcance y consideraciones

TechStore es una implementación académica destinada a demostrar los principios de una arquitectura de microservicios y la integración de diferentes tecnologías.

Los pagos son simulados y no existe una integración con instituciones financieras reales.

Los despliegues se encuentran orientados a un entorno local de desarrollo y demostración.

La escalabilidad implementada es manual y no incluye un Horizontal Pod Autoscaler.

Los mecanismos de idempotencia y recuperación permiten reintentar operaciones registradas, pero no sustituyen todos los mecanismos de recuperación y reconciliación necesarios en un sistema comercial de producción.

Las últimas verificaciones de infraestructura fueron satisfactorias. Sin embargo, queda como observación una incidencia de inicio de sesión desde Angular en Kubernetes que no se terminó de diagnosticar, así como la repetición de una instalación integral desde un entorno completamente limpio.

## 28. Documentación adicional

La documentación de diseño y los contratos técnicos se encuentran disponibles dentro del repositorio:

- [Arquitectura del sistema](documentacion/arquitectura/ARQUITECTURA.md)
- [Diseño de bases de datos](documentacion/arquitectura/BASES_DE_DATOS.md)
- [Contratos de las APIs](documentacion/arquitectura/CONTRATOS_API.md)
- [Autenticación y seguridad](documentacion/arquitectura/AUTENTICACION.md)
- [Flujo de compra](documentacion/arquitectura/FLUJO_COMPRA.md)

## 29. Conclusión

El desarrollo de TechStore permitió implementar una arquitectura de microservicios Multi-Stack mediante la integración de diferentes lenguajes, frameworks, motores de bases de datos y herramientas de infraestructura.

La separación de responsabilidades permitió desarrollar componentes independientes, establecer contratos de comunicación y coordinar operaciones distribuidas dentro de un mismo sistema.

La utilización de Docker Compose facilitó la integración y ejecución local, mientras que Kubernetes permitió implementar mecanismos de orquestación, escalabilidad horizontal, administración de recursos y recuperación automática de Pods.

Asimismo, la incorporación de autenticación mediante JWT, autorización interna, reservas de inventario e idempotencia permitió abordar problemas relacionados con la seguridad y la consistencia de operaciones distribuidas.

El proyecto constituye una aplicación práctica de los conceptos de arquitectura de microservicios, contenerización y orquestación estudiados durante la asignatura.

---

**TechStore — Arquitectura de Microservicios Multi-Stack**

Tecnológico Nacional de México — Instituto Tecnológico de Celaya

Ingeniería en Sistemas Computacionales | Agosto–Diciembre 2026