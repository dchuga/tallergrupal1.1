package ec.edu.espe.gimnasio_api.controller;

import ec.edu.espe.gimnasio_api.dto.MembresiaPorVencerDTO;
import ec.edu.espe.gimnasio_api.dto.RankingAsistenciaDTO;
import ec.edu.espe.gimnasio_api.dto.ResumenPlanDTO;
import ec.edu.espe.gimnasio_api.service.ReporteMembresiaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Unidad 2 - Endpoints de los reportes construidos con programación funcional.
 */
@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteMembresiaService reporteService;

    public ReporteController(ReporteMembresiaService reporteService) {
        this.reporteService = reporteService;
    }

    // GET /api/reportes/membresias-por-vencer?dias=7
    @GetMapping("/membresias-por-vencer")
    public ResponseEntity<List<MembresiaPorVencerDTO>> membresiasPorVencer(
            @RequestParam(defaultValue = "7") int dias) {
        return ResponseEntity.ok(reporteService.listarPorVencer(dias));
    }

    // GET /api/reportes/resumen-planes
    @GetMapping("/resumen-planes")
    public ResponseEntity<List<ResumenPlanDTO>> resumenPlanes() {
        return ResponseEntity.ok(reporteService.resumenPorPlan());
    }

    // GET /api/reportes/ranking-asistencias?dias=30&limite=5
    @GetMapping("/ranking-asistencias")
    public ResponseEntity<List<RankingAsistenciaDTO>> rankingAsistencias(
            @RequestParam(defaultValue = "30") int dias,
            @RequestParam(defaultValue = "5") int limite) {
        return ResponseEntity.ok(reporteService.rankingAsistencias(dias, limite));
    }
}
