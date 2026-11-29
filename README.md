# TechStore — Arquitectura de Microservicios en Kubernetes

Plataforma de comercio electrónico basada en microservicios políglotas, desplegada sobre Kubernetes con persistencia en PostgreSQL y MongoDB, y frontend en Angular.

## Arquitectura y Servicios

| Servicio | Stack / Lenguaje | Imagen Docker | Base de Datos | Responsabilidad |
| :--- | :--- | :--- | :--- | :--- |
| `frontend` | Angular (`4200`) | `tienda/frontend:1.0.2` | — | Catálogo, carrito, checkout, historial de pedidos y reseñas. |
| `api-usuarios` | PHP | `tienda/api-usuarios:1.0.0` | PostgreSQL | Registro, autenticación JWT y gestión de perfiles. |
| `api-productos` | PHP | `tienda/api-productos:1.0.0` | PostgreSQL | Catálogo de artículos, precios y metadatos. |
| `api-inventario` | Go | `tienda/api-inventario:1.0.0` | PostgreSQL | Control y descuento de stock en almacén. |
| `api-carrito` | Python / FastAPI | `tienda/api-carrito:1.0.0` | PostgreSQL | Gestión persistente de carritos e ítems por usuario. |
| `api-pedidos` | PHP | `tienda/api-pedidos:1.0.2` | PostgreSQL | Orquestación de checkout, creación y consulta de órdenes. |
| `api-pagos` | Python / FastAPI | `tienda/api-pagos:1.0.0` | PostgreSQL | Procesamiento de pagos con control de idempotencia (`idx_un_pago_aprobado`). |
| `api-envios` | Python / FastAPI | `tienda/api-envios:1.0.0` | PostgreSQL | Cotización por código postal, generación de guías y rastreo. |
| `api-resenas` | Python / FastAPI | `tienda/api-resenas:1.0.0` | MongoDB | Calificaciones y comentarios de productos. |

## Estructura del Repositorio

```text
├── api-carrito/        # Microservicio de carrito (Python / FastAPI)
├── api-envios/         # Microservicio de envíos y guías (Python / FastAPI)
├── api-inventario/     # Microservicio de inventario y stock (Go)
├── api-pagos/          # Microservicio de pagos idempotentes (Python / FastAPI)
├── api-pedidos/        # Microservicio orquestador de órdenes (PHP)
├── api-productos/      # Microservicio de catálogo de productos (PHP)
├── api-resenas/        # Microservicio de reseñas en MongoDB (Python / FastAPI)
├── api-usuarios/       # Microservicio de usuarios y JWT (PHP)
├── frontend-tienda/    # Aplicación web cliente (Angular + Nginx)
├── kubernetes/         # Manifiestos de Kubernetes (namespace, configmaps, storage, statefulsets, services, jobs, deployments)
├── database/           # Scripts de inicialización de PostgreSQL y MongoDB
└── scripts/            # Utilidades de despliegue, migración y verificación
```

## Requisitos Previos

* Docker Desktop (o motor de contenedores compatible) con Kubernetes habilitado (o `minikube` / `kind`).
* `kubectl` configurado apuntando al clúster local.

## Despliegue en Kubernetes (Paso a Paso)

1. **Construir las imágenes Docker locales:**
   ```bash
   for svc in api-usuarios api-productos api-inventario api-carrito api-pagos api-envios api-resenas; do
     docker build -t tienda/$svc:1.0.0 ./$svc
   done
   docker build -t tienda/api-pedidos:1.0.2 ./api-pedidos
   docker build -t tienda/frontend:1.0.2 ./frontend-tienda
   ```
   *(Si usas `minikube`, ejecuta `eval $(minikube docker-env)` antes de construir las imágenes).*

2. **Crear el namespace, ConfigMaps, almacenamiento y Secretos:**
   ```bash
   kubectl apply -f kubernetes/namespace.yaml
   kubectl apply -f kubernetes/configmaps/
   kubectl apply -f kubernetes/storage/
   ```
   Asegúrate de crear los secretos locales en el namespace `tienda` (`postgres-secret`, `mongodb-secret`, `jwt-public-secret` y llaves internas a partir de `.env.example` / `secrets/`).

3. **Desplegar las bases de datos y servicios de red:**
   ```bash
   kubectl apply -f kubernetes/statefulsets/
   kubectl apply -f kubernetes/services/
   kubectl wait --for=condition=ready pod -l app=postgres -n tienda --timeout=120s
   kubectl wait --for=condition=ready pod -l app=mongodb -n tienda --timeout=120s
   ```

4. **Ejecutar los Jobs de migración de bases de datos:**
   ```bash
   kubectl apply -f kubernetes/jobs/
   kubectl get jobs -n tienda
   ```

5. **Desplegar los microservicios y el frontend:**
   ```bash
   kubectl apply -f kubernetes/deployments/
   kubectl get pods -n tienda
   ```

6. **Exponer la tienda localmente:**
   ```bash
   kubectl port-forward -n tienda svc/frontend 14200:4200
   ```
   Abrir **`http://localhost:14200`** en el navegador.

## Seguridad e Idempotencia

* **Autenticación:** Validación mediante llaves RSA JWT montadas como secretos en Kubernetes (`jwt-public-secret`) y encabezados internos entre servicios.
* **Prevención de cobros duplicados:** `api-pagos` y el índice único parcial `idx_un_pago_aprobado` en PostgreSQL garantizan que una misma orden no pueda aprobarse más de una vez ante peticiones concurrentes o dobles clics.
