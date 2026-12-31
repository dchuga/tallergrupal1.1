package ec.edu.espe.gimnasio_api.reactivo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record VigenciaDTO(
        Long clienteId,
        String nombre,
        LocalDate fechaVencimiento,
        boolean vigente,
        long diasRestantes,
        OffsetDateTime consultadoEn) {
}