# TechStore — Plataforma de Comercio Electrónico Basada en Microservicios y Kubernetes

**TechStore** es una aplicación web distribuida de comercio electrónico diseñada bajo una arquitectura de **microservicios políglotas**, orquestada en **Kubernetes** y respaldada por persistencia híbrida en **PostgreSQL** y **MongoDB**.

El objetivo principal del sistema es desacoplar cada dominio de negocio del comercio electrónico (identidad, catálogo, inventario, carrito, órdenes, pagos, logística y reseñas) en servicios independientes que pueden desarrollarse, escalarse y desplegarse de manera autónoma, comunicándose a través de APIs REST y validación criptográfica mediante tokens JWT.

---

## 1. Descripción General de la Arquitectura

El ecosistema completo se ejecuta dentro del namespace `tienda` en Kubernetes y está dividido en cuatro capas principales:

1. **Capa de Presentación y Proxy Inverso (`frontend-tienda`):** Aplicación SPA desarrollada en Angular y servida mediante Nginx, la cual actúa como punto único de entrada para el usuario final y redirige las peticiones `/api/*` hacia los microservicios internos del clúster.
2. **Capa de Microservicios de Negocio (8 APIs):** Servicios independientes construidos en PHP, Python (FastAPI) y Go, cada uno responsable exclusivo de su lógica y de sus propias tablas o colecciones.
3. **Capa de Seguridad y Orquestación Interna:** Autenticación de usuarios mediante llaves RSA (`JWT`) y comunicación segura entre servicios internos (como `api-pedidos` coordinando inventario, pagos, envíos y carrito).
4. **Capa de Persistencia (`StatefulSets`):** Instancias persistentes de **PostgreSQL 16** (para datos transaccionales y relacionales) y **MongoDB 8** (para documentos flexibles de reseñas y calificaciones), inicializadas automáticamente mediante **Jobs** de Kubernetes.

---

## 2. Detalle del Frontend y los Microservicios (APIs)

### Frontend Web
* **`frontend` (`frontend-tienda/` — Angular + Nginx | Imagen: `tienda/frontend:1.0.2` | Puerto: `4200`)**
  * **Función:** Es la interfaz gráfica con la que interactúa el cliente desde el navegador.
  * **Características principales:**
    * Registro e inicio de sesión de usuarios con almacenamiento y envío automático del token JWT.
    * Exploración del catálogo de productos, vistas de detalle, disponibilidad de inventario en tiempo real y lectura/publicación de reseñas.
    * Gestión visual del carrito de compras con actualización de cantidades y cálculo de subtotales.
    * Flujo completo de *checkout*: selección de dirección y código postal, cotización de envío, confirmación de compra con bloqueo de doble clic para evitar cobros duplicados y visualización del comprobante de pago y guía de rastreo.
    * Historial de pedidos del usuario autenticado.
  * **Enrutamiento:** Nginx dentro del contenedor sirve los archivos estáticos de Angular y actúa como *reverse proxy* hacia los servicios internos de Kubernetes (`api-usuarios`, `api-productos`, `api-inventario`, `api-carrito`, `api-pedidos`, `api-pagos`, `api-envios`, `api-resenas`).

---

### Microservicios de Backend (APIs REST)

1. **`api-usuarios` (`api-usuarios/` — PHP | Imagen: `tienda/api-usuarios:1.0.0` | Base de datos: PostgreSQL)**
   * **Responsabilidad:** Gestión de identidad, registro de cuentas, inicio de sesión y administración de perfiles de usuario.
   * **Funcionamiento:** Valida las credenciales de acceso, almacena contraseñas de forma segura y emite tokens **JWT** firmados con llave privada RSA. Los demás microservicios validan dichos tokens utilizando la llave pública compartida (`jwt-public-secret`).

2. **`api-productos` (`api-productos/` — PHP | Imagen: `tienda/api-productos:1.0.0` | Base de datos: PostgreSQL)**
   * **Responsabilidad:** Administración del catálogo maestro de artículos de la tienda.
   * **Funcionamiento:** Provee los endpoints para listar productos, consultar detalles individuales, precios, descripciones, imágenes y categorías. Trabaja en conjunto con `api-inventario` para mostrar si un artículo tiene existencias disponibles.

3. **`api-inventario` (`api-inventario/` — Go | Imagen: `tienda/api-inventario:1.0.0` | Base de datos: PostgreSQL)**
   * **Responsabilidad:** Control estricto de existencias y stock en almacén.
   * **Funcionamiento:** Desarrollado en Go para ofrecer alta concurrencia y baja latencia en consultas y descuentos de inventario. Permite verificar disponibilidad antes de agregar al carrito y ejecuta el descuento real de unidades cuando `api-pedidos` confirma una orden de compra.

4. **`api-carrito` (`api-carrito/` — Python / FastAPI | Imagen: `tienda/api-carrito:1.0.0` | Base de datos: PostgreSQL)**
   * **Responsabilidad:** Gestión persistente del carrito de compras por usuario.
   * **Funcionamiento:** Permite agregar productos, modificar cantidades, eliminar artículos y consultar el contenido actual del carrito almacenado en PostgreSQL (evitando que se pierda al recargar la página o cambiar de dispositivo). Tras completarse una compra exitosa, `api-pedidos` invoca su vaciado automático.

5. **`api-pedidos` (`api-pedidos/` — PHP | Imagen: `tienda/api-pedidos:1.0.2` | Base de datos: PostgreSQL)**
   * **Responsabilidad:** Orquestador central del proceso de compra (*checkout*) e historial de órdenes.
   * **Funcionamiento:** Coordina la transacción distribuida cuando el cliente confirma su compra:
     1. Valida el contenido del carrito y calcula totales.
     2. Registra la orden en estado inicial y solicita a `api-inventario` el descuento de stock.
     3. Solicita el cobro a `api-pagos`.
     4. Genera el envío logístico mediante `api-envios`.
     5. Vacía el carrito del usuario en `api-carrito` y expone el historial detallado de órdenes.

6. **`api-pagos` (`api-pagos/` — Python / FastAPI | Imagen: `tienda/api-pagos:1.0.0` | Base de datos: PostgreSQL)**
   * **Responsabilidad:** Procesamiento de pagos y garantía de idempotencia financiera.
   * **Funcionamiento:** Recibe las solicitudes de cobro asociadas a una orden, valida el monto y registra la transacción aprobada o rechazada. Implementa **idempotencia estricta** respaldada por el índice único parcial `idx_un_pago_aprobado` en PostgreSQL, lo que impide que una misma orden pueda cobrarse dos veces ante reintentos de red o peticiones simultáneas.

7. **`api-envios` (`api-envios/` — Python / FastAPI | Imagen: `tienda/api-envios:1.0.0` | Base de datos: PostgreSQL)**
   * **Responsabilidad:** Cotización logística, generación de guías y rastreo de paquetes.
   * **Funcionamiento:** Calcula el costo y tiempo estimado de entrega a partir del código postal de destino durante el checkout. Una vez aprobado el pago, genera una guía de rastreo única con estado inicial `PREPARANDO` y permite consultar el seguimiento del envío.

8. **`api-resenas` (`api-resenas/` — Python / FastAPI | Imagen: `tienda/api-resenas:1.0.0` | Base de datos: MongoDB)**
   * **Responsabilidad:** Gestión de calificaciones y opiniones de clientes sobre los productos.
   * **Funcionamiento:** Utiliza **MongoDB** como base de datos documental para almacenar reseñas con puntuación, título, comentario, autor y fecha de publicación, permitiendo consultar las valoraciones de cada artículo y publicar nuevas opiniones desde el detalle del producto.

---

## 3. Flujo Completo de Operación (De Punta a Punta)

1. **Registro y Autenticación:** El usuario se registra o inicia sesión en Angular $\rightarrow$ `api-usuarios` valida y devuelve un token JWT.
2. **Navegación del Catálogo:** El frontend consulta los artículos en `api-productos`, su stock disponible en `api-inventario` y sus calificaciones en `api-resenas`.
3. **Armado del Carrito:** Al añadir artículos, `api-carrito` guarda los ítems vinculados al usuario en PostgreSQL.
4. **Proceso de Checkout:**
   * El usuario ingresa su dirección y código postal; el frontend cotiza el envío con `api-envios`.
   * Al confirmar el pedido, `api-pedidos` orquesta la creación de la orden, descuenta el inventario en `api-inventario`, procesa el cobro único en `api-pagos`, genera la guía logística en `api-envios` y limpia el carrito en `api-carrito`.
5. **Post-Venta:** El cliente puede revisar su orden en el historial y publicar una reseña del producto adquirido en `api-resenas`.

---

## 4. Estructura del Repositorio

```text
tienda-microservicios/
├── api-carrito/          # Microservicio de carrito de compras (Python / FastAPI)
├── api-envios/           # Microservicio de cotización y guías de envío (Python / FastAPI)
├── api-inventario/       # Microservicio de control y descuento de stock (Go)
├── api-pagos/            # Microservicio de procesamiento de pagos idempotentes (Python / FastAPI)
├── api-pedidos/          # Microservicio orquestador de órdenes y checkout (PHP)
├── api-productos/        # Microservicio de catálogo de productos (PHP)
├── api-resenas/          # Microservicio de reseñas y calificaciones en MongoDB (Python / FastAPI)
├── api-usuarios/         # Microservicio de registro, login y emisión JWT (PHP)
├── frontend-tienda/      # Aplicación web cliente (Angular + Nginx reverse proxy)
├── kubernetes/           # Manifiestos declarativos de Kubernetes organizados por capa:
│   ├── namespace.yaml    # Definición del namespace 'tienda'
│   ├── configmaps/       # Variables de entorno no sensibles y URLs internas de servicios
│   ├── storage/          # PersistentVolumeClaims (PVC) para PostgreSQL y MongoDB
│   ├── statefulsets/     # Despliegue con estado y sondas TCP/salud de PostgreSQL y MongoDB
│   ├── services/         # Servicios ClusterIP para comunicación interna entre pods
│   ├── jobs/             # Jobs de migración automática de esquemas y tablas SQL
│   └── deployments/      # Despliegues de los 8 microservicios y del frontend
├── database/             # Scripts SQL iniciales de PostgreSQL y JS de inicialización de MongoDB
├── documentacion/        # Diagramas de arquitectura, contratos de API y flujos
└── scripts/              # Scripts auxiliares de generación y validación
```

---


# TechStore — Arquitectura de Microservicios en Kubernetes

Plataforma de comercio electrónico basada en una arquitectura de microservicios políglotas, desplegada sobre Kubernetes con persistencia híbrida (PostgreSQL y MongoDB) y frontend desarrollado en Angular.

---

## Arquitectura del Sistema

El ecosistema está compuesto por un frontend web, ocho microservicios de backend desacoplados según su dominio de negocio y dos motores de bases de datos persistentes dentro del namespace `tienda`:

| Servicio | Stack / Tecnología | Base de Datos | Responsabilidad Principal |
| :--- | :--- | :--- | :--- |
| `frontend` | Angular (`4200`) | — | Interfaz de usuario: catálogo, detalle de productos, carrito, checkout, historial de pedidos y reseñas. |
| `api-usuarios` | PHP | PostgreSQL | Registro de usuarios, autenticación mediante JWT y administración de perfiles. |
| `api-productos` | PHP | PostgreSQL | Gestión del catálogo de artículos, precios, descripciones y categorías. |
| `api-inventario` | Go | PostgreSQL | Control de existencias en almacén, consulta de disponibilidad y descuento de stock tras compra. |
| `api-carrito` | Python / FastAPI | PostgreSQL | Persistencia del carrito de compras, agregado, actualización de cantidades y vaciado post-compra. |
| `api-pedidos` | PHP | PostgreSQL | Orquestación del proceso de checkout, creación de órdenes y consulta del historial del cliente. |
| `api-pagos` | Python / FastAPI | PostgreSQL | Procesamiento de transacciones con control estricto de idempotencia ante peticiones concurrentes. |
| `api-envios` | Python / FastAPI | PostgreSQL | Cotización de tarifas por código postal, generación de guías de rastreo y estado logístico. |
| `api-resenas` | Python / FastAPI | MongoDB | Creación y consulta de calificaciones y comentarios de productos. |

---

## Guía de Despliegue en Kubernetes

### 1. Crear el namespace y desplegar recursos base
```bash
kubectl create namespace tienda
kubectl apply -f k8s/ -n tienda
```

### 2. Inicializar las bases de datos y tablas en PostgreSQL
Una vez que el pod `postgres-0` esté en estado `Running`, carga los esquemas SQL correspondientes:

```bash
PG_POD=$(kubectl get pod -n tienda -l app=postgres -o jsonpath='{.items[0].metadata.name}')

for script in 03_envios.sql 06_carrito.sql 07_pagos.sql; do
  kubectl cp database/postgres/$script tienda/$PG_POD:/tmp/$script
  kubectl exec -n tienda $PG_POD -- psql -U tienda_admin -d postgres -f /tmp/$script
done
```

### 3. Verificar el estado de todos los pods
Asegúrate de que tanto las bases de datos (`postgres-0`, `mongodb-0`) como todos los microservicios y el frontend se encuentren en estado `1/1 Running`:

```bash
kubectl get pods -n tienda
```

### 4. Exponer la aplicación localmente
Abre un túnel hacia el servicio del frontend (que actúa también como proxy reverso hacia las APIs internas):

```bash
kubectl port-forward -n tienda svc/frontend 14200:4200
```

Ingresa desde tu navegador a: **`http://localhost:14200`**

---

## Flujo Funcional Verificado

1. **Autenticación:** Registro e inicio de sesión con emisión de token JWT validado entre microservicios.
2. **Catálogo e Inventario:** Visualización de productos con disponibilidad en tiempo real.
3. **Carrito Persistente:** Agregado de artículos que se conservan ante recargas de sesión.
4. **Checkout Integral:**
   * Cotización de envío mediante código postal (`api-envios`).
   * Generación de orden (`api-pedidos`) y descuento automático de inventario (`api-inventario`).
   * Aprobación de pago único con comprobante (`api-pagos`).
   * Creación de guía logística en estado `PREPARANDO` (`api-envios`).
   * Vaciado automático del carrito (`api-carrito`).
5. **Reseñas:** Publicación y visualización inmediata de comentarios y calificaciones almacenados en MongoDB (`api-resenas`).

---

## Seguridad, Idempotencia y Resiliencia

* **Autenticación y Comunicación Interna:** Uso de firmas JWT (`jwt-public-secret`) y cabeceras internas de autorización entre el orquestador (`api-pedidos`) y los servicios dependientes.
* **Idempotencia en Pagos:** El servicio `api-pagos`, respaldado por el índice único parcial `idx_un_pago_aprobado` en PostgreSQL y el bloqueo de interfaz en el checkout, garantiza que una misma orden nunca genere cobros duplicados ante dobles clics o reintentos de red.
* **Sondas de Salud en Kubernetes:** Configuradas mediante `startupProbe`, `readinessProbe` y `livenessProbe` para asegurar que los microservicios solo reciban tráfico cuando sus dependencias de base de datos están operativas.
