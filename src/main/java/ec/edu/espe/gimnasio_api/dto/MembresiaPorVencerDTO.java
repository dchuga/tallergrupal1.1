package ec.edu.espe.gimnasio_api.dto;

import java.time.LocalDate;

/**
 * Salida de la operación funcional "membresías por vencer".
 * Es un record: inmutable, así ninguna etapa del Stream puede modificarlo después de crearlo.
 */
public record MembresiaPorVencerDTO(
        Long clienteId,
        String nombre,
        String email,
        String plan,
        LocalDate fechaVencimiento,
        long diasRestantes) {
}
