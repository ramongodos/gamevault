# Política de seguridad — GameVault

## AuthController

| Ruta | Verbo | Quién puede |
|---|---|---|
| 
`/api/v1/auth/register`, `/api/v1/auth/login` | POST | Cualquiera |
| 
`/api/v1/auth/me` | GET | Cualquiera autenticado |

## VideojuegoController

| Ruta | Verbo | Quién puede |
|---|---|---|
| 
`/api/v1/videojuegos` (y toda subruta GET: filtros, búsquedas, consultas nativas...) | GET | Cualquiera |
| 
`/api/v1/videojuegos` | POST | Solo ADMIN |
| 
`/api/v1/videojuegos/{id}` | PUT, DELETE | Solo ADMIN |
| 
`/api/v1/videojuegos/descuento/{estudioId}` | POST | Solo ADMIN |

## EstudioController

| Ruta | Verbo | Quién puede |
|---|---|---|
| 
`/api/v1/estudios` (y toda subruta GET: /{id}, ranking, ranking-con-posicion...) | GET | Cualquiera |
| 
`/api/v1/estudios` | POST | Solo ADMIN |
| 
`/api/v1/estudios/{id}` | PUT, DELETE | Solo ADMIN |
| 
`/api/v1/estudios/{id}/ajustar-precio` | POST | Solo ADMIN |

## Infraestructura y documentación

| Ruta | Verbo | Quién puede |
|---|---|---|
| 
`/actuator/health` | GET | Cualquiera |
| 
`/documentacion`, `/swagger-ui/**`, `/v3/api-docs/**`, `/error` | — | Cualquiera |
| Todo lo demás | — | Nadie |