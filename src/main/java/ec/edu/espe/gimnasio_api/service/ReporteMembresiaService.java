package ec.edu.espe.gimnasio_api.service;

import ec.edu.espe.gimnasio_api.dto.MembresiaPorVencerDTO;
import ec.edu.espe.gimnasio_api.dto.RankingAsistenciaDTO;
import ec.edu.espe.gimnasio_api.dto.ResumenPlanDTO;

import java.util.List;

/**
 * Unidad 2 - Programación funcional.
 * Reportes del gimnasio construidos con expresiones lambda, interfaces funcionales y Streams API.
 */
public interface ReporteMembresiaService {

    /** Clientes con plan activo cuya membresía vence en los próximos {@code dias} días. */
    List<MembresiaPorVencerDTO> listarPorVencer(int dias);

    /** Clientes agrupados por plan: total, vigentes, vencidos e ingreso de las membresías vigentes. */
    List<ResumenPlanDTO> resumenPorPlan();

    /** Los {@code limite} clientes con más asistencias en los últimos {@code dias} días. */
    List<RankingAsistenciaDTO> rankingAsistencias(int dias, int limite);
}
