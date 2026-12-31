# Programación funcional y Streams API (Unidad 2)

Responsable: Sarai Panta

## Qué se agregó

El caso del Grupo 11 (gimnasio) pide trabajar con las **membresías por vencer**. Sobre la API de la
Unidad 1 se agregó el servicio `ReporteMembresiaServiceImpl` y el controlador `ReporteController`,
con tres reportes construidos con lambdas, interfaces funcionales y Streams.

| Endpoint | Operación de Streams | Para qué sirve |
|---|---|---|
| `GET /api/reportes/membresias-por-vencer?dias=7` | `filter` + `map` + `sorted` | Avisar a los clientes cuya membresía vence pronto |
| `GET /api/reportes/resumen-planes` | `groupingBy` + `count` + `reduce` | Ver cuántos clientes tiene cada plan, cuántos están vigentes y cuánto suman |
| `GET /api/reportes/ranking-asistencias?dias=30&limite=5` | `groupingBy` + `counting` + `sorted` + `limit` | Ver los clientes que más asisten |

## Origen, entradas, transformaciones y salidas

**1. Membresías por vencer**
- Origen: `ClienteRepository.buscarPorVencerEntre(desde, hasta)`. La base de datos filtra por fecha y trae el plan con `JOIN FETCH`.
- Entrada: `dias` (1 a 90).
- Transformación: `filter(TIENE_PLAN_ACTIVO)` descarta planes inactivos; `map` convierte cada `Cliente` en `MembresiaPorVencerDTO` y calcula los días restantes; `sorted` ordena por urgencia y luego por nombre.
- Salida: lista inmutable de `MembresiaPorVencerDTO`.

**2. Resumen por plan**
- Origen: `ClienteRepository.buscarTodosConPlan()`.
- Entrada: ninguna; se usa la fecha de hoy.
- Transformación: `groupingBy` agrupa por nombre del plan; con el `Predicate` "vigente" y su `negate()` se cuentan vigentes y vencidos; `reduce(BigDecimal.ZERO, BigDecimal::add)` suma el precio de las membresías vigentes.
- Salida: lista inmutable de `ResumenPlanDTO`, del plan con más clientes al de menos.

**3. Ranking de asistencias**
- Origen: `AsistenciaRepository.buscarDesdeConCliente(desde)`. La base de datos filtra por fecha.
- Entrada: `dias` (1 a 90) y `limite` (1 a 50).
- Transformación: `groupingBy(..., counting())` cuenta asistencias por cliente; `sorted` ordena de mayor a menor; `limit` se queda con los primeros.
- Salida: lista inmutable de `RankingAsistenciaDTO`.

Si `dias` o `limite` están fuera de rango, el servicio lanza `ReglaNegocioException`.

## Interfaces funcionales y por qué

| Interfaz | Dónde | Justificación |
|---|---|---|
| `Predicate<Cliente>` | `TIENE_PLAN_ACTIVO`, `membresiaVigente(hoy)` | Son reglas de negocio reutilizables y combinables (`negate()` da los vencidos) |
| `Function<Cliente, MembresiaPorVencerDTO>` | `aAlerta` | Separa la conversión entidad → DTO del resto del flujo sin modificar la entidad |
| `Supplier<LocalDate>` | `hoy` | En producción es `LocalDate::now`; en las pruebas se fija una fecha para obtener siempre el mismo resultado |
| `Comparator<T>` | `porUrgencia` y ordenamientos | Ordenamiento declarativo y encadenable con `thenComparing` |
| `BinaryOperator<BigDecimal>` | `SUMAR = BigDecimal::add` | Operación de reducción para sumar dinero sin perder precisión |

## Decisiones de diseño

- **La base de datos filtra primero.** Los filtros por fecha van en las consultas JPQL; los Streams solo procesan el conjunto ya acotado, como pide el enunciado.
- **Sin consultas extra.** `JOIN FETCH` trae el plan o el cliente junto con cada fila, así el Stream no dispara consultas por cada elemento.
- **Sin modificar colecciones originales.** Cada operación crea un Stream nuevo y termina en `toList()`, que devuelve una lista inmutable; los DTO son `record`, también inmutables. Una prueba unitaria verifica que la lista del repositorio queda igual.
- **Escala.** Para el volumen de un gimnasio el resumen por plan es adecuado; con muchos miles de clientes convendría mover el conteo a un `GROUP BY` en la base de datos.

## Pruebas

- `ReporteRepositoryTest` (`@DataJpaTest`, H2): 3 pruebas de las consultas nuevas.
- `ReporteMembresiaServiceImplTest` (JUnit 5 + Mockito, patrón AAA): 4 pruebas, una por operación y un caso de error.

Ejecutar: `./mvnw test` (en Windows: `mvnw.cmd test`).
