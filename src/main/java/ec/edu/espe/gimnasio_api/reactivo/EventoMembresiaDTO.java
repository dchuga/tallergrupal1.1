package ec.edu.espe.gimnasio_api.reactivo;

import ec.edu.espe.gimnasio_api.dto.MembresiaPorVencerDTO;

import java.time.OffsetDateTime;

public record EventoMembresiaDTO(
        String tipo,
        String mensaje,
        MembresiaPorVencerDTO membresia,
        OffsetDateTime emitidoEn) {
}