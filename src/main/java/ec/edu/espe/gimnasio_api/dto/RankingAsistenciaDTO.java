package ec.edu.espe.gimnasio_api.dto;

/**
 * Salida de la operación funcional "ranking de asistencias" (agrupación + ordenamiento).
 */
public record RankingAsistenciaDTO(
        Long clienteId,
        String nombre,
        long totalAsistencias) {
}
