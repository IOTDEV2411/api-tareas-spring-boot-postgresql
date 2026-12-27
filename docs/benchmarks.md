# Benchmark — Conexión HTTP reutilizada frente a una nueva por petición

**Conclusión:** reutilizar la conexión HTTP reduce la latencia mediana alrededor de un 32 %.

## Qué capa se mide

`GET /api/tasks/{id}` atraviesa dos conexiones distintas:

```text
cliente ──(1) conexión HTTP──► Tomcat ──► service ──► HikariCP ──(2) conexión JDBC──► PostgreSQL
```

- El benchmark solo cambia la **(1)**: reutilizada (*keep-alive*) o nueva en cada petición (`Connection: close`).
- La **(2)** es igual en ambos modos: HikariCP mantiene abiertas las conexiones JDBC y las presta a cada petición. Por eso la
  diferencia **no** indica cuánto cuesta conectar con PostgreSQL. Para medirlo habría que comparar el pool con una
  conexión JDBC directa.

## Método

- [`scripts/Benchmark.java`](../scripts/Benchmark.java), sin dependencias: `HttpClient` de Java, HTTP/1.1.
- El mismo cliente en los dos modos, dentro de un solo proceso. Lanzar un `curl` por petición mediría también el arranque
  del proceso.
- 1000 peticiones de calentamiento por modo, que se descartan.
- 2000 peticiones medidas por modo, en serie, alternando bloques de 200 para que ambos sufran las mismas condiciones.
- El script crea una tarea y la borra al terminar.

```bash
java scripts/Benchmark.java
```

## Resultados

Medido el 2026-12-27 contra `tasks_db`, en PostgreSQL 18 local. Windows 11, Intel Core i7-1065G7, 32 GB de RAM y Java 25.0.1.
Dos pasadas seguidas, con la misma API en marcha:

| Pasada | Modo HTTP | p50 (ms) | p95 (ms) |
|---|---|---|---|
| 1 | Reutilizada (*keep-alive*) | 4,62 | 6,97 |
| 1 | Nueva (`Connection: close`) | 6,78 | 9,69 |
| 2 | Reutilizada (*keep-alive*) | 8,95 | 13,23 |
| 2 | Nueva (`Connection: close`) | 13,29 | 17,89 |

| Reducción con *keep-alive* | p50 | p95 |
|---|---|---|
| Pasada 1 | 31,9 % | 28,1 % |
| Pasada 2 | 32,7 % | 26,0 % |

- **La mejora relativa es estable; los tiempos absolutos, no.** La segunda pasada fue casi el doble de lenta en ambos modos.
  No se ha investigado la causa. Por eso la conclusión se apoya en el porcentaje, no en los milisegundos.
- **Aplicación práctica:** un cliente que haga varias peticiones debe reutilizar la conexión. Tomcat ya la mantiene abierta
  por defecto, así que la API no necesita cambios.

## Límites

- Solo dos pasadas, en un portátil de uso diario con otros programas abiertos.
- Cliente, API y base de datos en el mismo equipo: no hay latencia de red, y abrir una conexión cuesta menos que en remoto.
- Peticiones en serie: mide latencia, no rendimiento con carga concurrente.
- Una sola fila y una sola consulta por clave primaria.
