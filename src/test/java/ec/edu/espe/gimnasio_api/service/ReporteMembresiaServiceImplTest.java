package ec.edu.espe.gimnasio_api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.espe.gimnasio_api.dto.MembresiaPorVencerDTO;
import ec.edu.espe.gimnasio_api.dto.RankingAsistenciaDTO;
import ec.edu.espe.gimnasio_api.dto.ResumenPlanDTO;
import ec.edu.espe.gimnasio_api.entity.Asistencia;
import ec.edu.espe.gimnasio_api.entity.Cliente;
import ec.edu.espe.gimnasio_api.entity.Plan;
import ec.edu.espe.gimnasio_api.exception.ReglaNegocioException;
import ec.edu.espe.gimnasio_api.repository.AsistenciaRepository;
import ec.edu.espe.gimnasio_api.repository.ClienteRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unidad 2 - Pruebas unitarias de las operaciones funcionales (Streams) con Mockito.
 * La fecha de "hoy" se fija con un Supplier para que los resultados sean reproducibles.
 */
class ReporteMembresiaServiceImplTest {

    private static final LocalDate HOY = LocalDate.of(2027, 1, 10);

    private final ClienteRepository clienteRepository = mock(ClienteRepository.class);
    private final AsistenciaRepository asistenciaRepository = mock(AsistenciaRepository.class);
    private final ReporteMembresiaServiceImpl servicio =
            new ReporteMembresiaServiceImpl(clienteRepository, asistenciaRepository, () -> HOY);

    private static Plan plan(String nombre, String precio, boolean activo) {
        Plan plan = new Plan();
        plan.setNombre(nombre);
        plan.setPrecio(new BigDecimal(precio));
        plan.setDuracionDias(30);
        plan.setActivo(activo);
        return plan;
    }

    private static Cliente cliente(long id, String nombre, Plan plan, LocalDate vencimiento) {
        Cliente cliente = new Cliente();
        cliente.setId(id);
        cliente.setNombre(nombre);
        cliente.setEmail(nombre.toLowerCase() + "@mail.com");
        cliente.setPlan(plan);
        cliente.setFechaVencimientoMembresia(vencimiento);
        return cliente;
    }

    private static Asistencia asistencia(Cliente cliente) {
        Asistencia asistencia = new Asistencia();
        asistencia.setCliente(cliente);
        asistencia.setFechaHoraIngreso(HOY.atTime(8, 0));
        return asistencia;
    }

    @Test
    void listarPorVencer_filtraPlanesInactivosYOrdenaPorUrgencia() {
        // Arrange
        Plan activo = plan("Mensual", "30.00", true);
        Plan inactivo = plan("Promo", "10.00", false);
        List<Cliente> desdeBd = new ArrayList<>(List.of(
                cliente(1, "Bruno", activo, HOY.plusDays(5)),
                cliente(2, "Ana", activo, HOY.plusDays(1)),
                cliente(3, "Carla", inactivo, HOY.plusDays(2))));
        when(clienteRepository.buscarPorVencerEntre(HOY, HOY.plusDays(7))).thenReturn(desdeBd);

        // Act
        List<MembresiaPorVencerDTO> resultado = servicio.listarPorVencer(7);

        // Assert: Carla se filtra (plan inactivo); Ana va primero (vence antes)
        assertEquals(2, resultado.size());
        assertEquals("Ana", resultado.get(0).nombre());
        assertEquals(1, resultado.get(0).diasRestantes());
        assertEquals("Bruno", resultado.get(1).nombre());
        assertEquals(5, resultado.get(1).diasRestantes());
        // La lista original no se modificó
        assertEquals(3, desdeBd.size());
        assertEquals("Bruno", desdeBd.get(0).getNombre());
    }

    @Test
    void resumenPorPlan_agrupaCuentaYSumaIngresosVigentes() {
        // Arrange
        Plan mensual = plan("Mensual", "30.00", true);
        Plan anual = plan("Anual", "250.00", true);
        when(clienteRepository.buscarTodosConPlan()).thenReturn(List.of(
                cliente(1, "Ana", mensual, HOY.plusDays(10)),
                cliente(2, "Bruno", mensual, HOY),              // vence hoy: todavía vigente
                cliente(3, "Carla", mensual, HOY.minusDays(1)), // vencida
                cliente(4, "Diego", anual, HOY.plusDays(200))));

        // Act
        List<ResumenPlanDTO> resultado = servicio.resumenPorPlan();

        // Assert
        assertEquals(2, resultado.size());
        ResumenPlanDTO primero = resultado.get(0);
        assertEquals("Mensual", primero.plan());
        assertEquals(3, primero.totalClientes());
        assertEquals(2, primero.vigentes());
        assertEquals(1, primero.vencidos());
        assertEquals(0, new BigDecimal("60.00").compareTo(primero.ingresoVigente()));
        assertEquals("Anual", resultado.get(1).plan());
        assertEquals(0, new BigDecimal("250.00").compareTo(resultado.get(1).ingresoVigente()));
    }

    @Test
    void rankingAsistencias_cuentaPorClienteOrdenaYLimita() {
        // Arrange: Ana 3 asistencias, Bruno 2, Carla 1
        Plan mensual = plan("Mensual", "30.00", true);
        Cliente ana = cliente(1, "Ana", mensual, HOY.plusDays(10));
        Cliente bruno = cliente(2, "Bruno", mensual, HOY.plusDays(10));
        Cliente carla = cliente(3, "Carla", mensual, HOY.plusDays(10));
        LocalDateTime desde = HOY.minusDays(30).atStartOfDay();
        when(asistenciaRepository.buscarDesdeConCliente(desde)).thenReturn(List.of(
                asistencia(bruno), asistencia(ana), asistencia(carla),
                asistencia(ana), asistencia(bruno), asistencia(ana)));

        // Act
        List<RankingAsistenciaDTO> resultado = servicio.rankingAsistencias(30, 2);

        // Assert: solo los 2 primeros, de mayor a menor
        assertEquals(2, resultado.size());
        assertEquals(new RankingAsistenciaDTO(1L, "Ana", 3), resultado.get(0));
        assertEquals(new RankingAsistenciaDTO(2L, "Bruno", 2), resultado.get(1));
    }

    @Test
    void listarPorVencer_conDiasFueraDeRango_lanzaReglaNegocio() {
        // Act + Assert
        ReglaNegocioException error =
                assertThrows(ReglaNegocioException.class, () -> servicio.listarPorVencer(0));

        assertTrue(error.getMessage().contains("dias"));
        verify(clienteRepository, never()).buscarPorVencerEntre(any(), any());
    }
}
