package ec.edu.espe.gimnasio_api.dto;

import java.math.BigDecimal;

/**
 * Salida de la operación funcional "resumen por plan" (agrupación + reducción).
 */
public record ResumenPlanDTO(
        String plan,
        long totalClientes,
        long vigentes,
        long vencidos,
        BigDecimal ingresoVigente) {
}
