# creativamente-gateway

API Gateway (Spring Cloud Gateway) de CreativaMente. Puerto **8080**.

| Variable        | Por defecto             | Descripción                                   |
|-----------------|-------------------------|-----------------------------------------------|
| `BACKEND_URL`   | `http://localhost:8081` | URL del backend Spring Boot                   |
| `FRONTEND_URL`  | `http://localhost:5173` | Origen del frontend permitido por CORS        |

Ejecutar: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`).
Probar: `http://localhost:8080/swagger-ui.html`.
