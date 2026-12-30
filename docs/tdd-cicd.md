# Implementación de TDD y CI/CD - Gimnasio API

## 1. Objetivo
Aplicar el ciclo **TDD (Test-Driven Development)** en la lógica de cálculo de descuentos por membresía y validar automáticamente el proyecto mediante **GitHub Actions (CI)**.

## 2. Ciclo TDD (`MembresiaDescuentoService`)
- **Ubicación de pruebas:** `src/test/java/ec/edu/espe/gimnasio_api/service/MembresiaDescuentoServiceTest.java`
- **Ubicación del servicio:** `src/main/java/ec/edu/espe/gimnasio_api/service/MembresiaDescuentoService.java`

### Fases ejecutadas
1. **RED:** Se escribieron 4 pruebas unitarias con JUnit 5 (descuento anual 20%, semestral 10%, mensual 0% y validación de precio inválido). La compilación/ejecución falló porque el servicio aún no existía.
2. **GREEN:** Se implementó la lógica mínima en `MembresiaDescuentoService` para pasar las 18 pruebas del proyecto (`BUILD SUCCESS`).
3. **REFACTOR:** Se extrajeron constantes (`DESCUENTO_ANUAL`, `DESCUENTO_SEMESTRAL`, `SIN_DESCUENTO`), se usó `switch` con `Locale.ROOT` y se añadió validación para `tipoPlan` nulo o vacío.

## 3. Integración Continua (GitHub Actions)
- **Workflow:** `.github/workflows/ci.yml`
- **Entorno:** `ubuntu-latest` con **JDK 25 (Eclipse Temurin)** y caché de Maven.
- **Disparadores:** `push` en todas las ramas (`"**"`) y `pull_request` hacia `main`.
- **Pasos principales:** `mvn -B clean compile` y `mvn -B test`.

### Evidencia de validación en CI
| Ejecución | Commit | Descripción | Estado |
| :--- | :--- | :--- | :--- |
| CI #8 | `e0b3baa` | Workflow habilitado en todas las ramas | ✅ Success |
| CI #9 | `bbdf8b8` | Fallo intencional en prueba (`80.0` → `999.0`) | ❌ Failure |
| CI #10 | `9518228` | `git revert` del fallo temporal | ✅ Success |