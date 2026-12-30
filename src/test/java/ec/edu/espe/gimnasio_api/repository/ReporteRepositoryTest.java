package ec.edu.espe.gimnasio_api.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.espe.gimnasio_api.entity.Asistencia;
import ec.edu.espe.gimnasio_api.entity.Cliente;
import ec.edu.espe.gimnasio_api.entity.Plan;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

/**
 * Unidad 2 - Pruebas de repositorio (@DataJpaTest sobre H2) de las consultas
 * que alimentan las operaciones de programación funcional.
 * Cada prueba sigue el patrón AAA (Arrange / Act / Assert).
 */
@DataJpaTest
class ReporteRepositoryTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private AsistenciaRepository asistenciaRepository;

    private Plan mensual;

    @BeforeEach
    void preparar() {
        mensual = new Plan();
        mensual.setNombre("Mensual");
        mensual.setPrecio(new BigDecimal("30.00"));
        mensual.setDuracionDias(30);
        entityManager.persist(mensual);
    }

    private Cliente crearCliente(String cedula, String email, LocalDate vencimiento) {
        Cliente cliente = new Cliente();
        cliente.setCedula(cedula);
        cliente.setNombre("Cliente " + cedula);
        cliente.setEmail(email);
        cliente.setFechaVencimientoMembresia(vencimiento);
        cliente.setPlan(mensual);
        entityManager.persist(cliente);
        return cliente;
    }

    private void registrarAsistencia(Cliente cliente, LocalDateTime fechaHora) {
        Asistencia asistencia = new Asistencia();
        asistencia.setCliente(cliente);
        asistencia.setFechaHoraIngreso(fechaHora);
        entityManager.persist(asistencia);
    }

    @Test
    void buscarPorVencerEntre_devuelveSoloLasMembresiasDentroDeLaVentana() {
        // Arrange: una vence en 3 días (dentro), una en 20 días (fuera) y una ya vencida (fuera)
        LocalDate hoy = LocalDate.now();
        crearCliente("0911111111", "dentro@mail.com", hoy.plusDays(3));
        crearCliente("0922222222", "lejos@mail.com", hoy.plusDays(20));
        crearCliente("0933333333", "vencido@mail.com", hoy.minusDays(2));
        entityManager.flush();
        entityManager.clear(); // se fuerza a leer desde la base de datos, no desde la caché

        // Act
        List<Cliente> resultado = clienteRepository.buscarPorVencerEntre(hoy, hoy.plusDays(7));

        // Assert: solo el cliente dentro de la ventana y con su plan ya cargado (JOIN FETCH)
        assertEquals(1, resultado.size());
        assertEquals("0911111111", resultado.get(0).getCedula());
        assertEquals("Mensual", resultado.get(0).getPlan().getNombre());
    }

    @Test
    void buscarDesdeConCliente_devuelveSoloAsistenciasRecientesConSuCliente() {
        // Arrange: dos asistencias recientes y una antigua
        Cliente ana = crearCliente("0944444444", "ana@mail.com", LocalDate.now().plusDays(30));
        registrarAsistencia(ana, LocalDateTime.now().minusDays(1));
        registrarAsistencia(ana, LocalDateTime.now().minusDays(5));
        registrarAsistencia(ana, LocalDateTime.now().minusDays(60));
        entityManager.flush();
        entityManager.clear();

        // Act
        List<Asistencia> resultado =
                asistenciaRepository.buscarDesdeConCliente(LocalDateTime.now().minusDays(30));

        // Assert: la asistencia de hace 60 días queda fuera y el cliente viene cargado
        assertEquals(2, resultado.size());
        assertTrue(resultado.stream()
                .allMatch(a -> "0944444444".equals(a.getCliente().getCedula())));
    }

    @Test
    void buscarTodosConPlan_traeCadaClienteConSuPlan() {
        // Arrange
        crearCliente("0955555555", "uno@mail.com", LocalDate.now().plusDays(10));
        crearCliente("0966666666", "dos@mail.com", LocalDate.now().minusDays(10));
        entityManager.flush();
        entityManager.clear();

        // Act
        List<Cliente> resultado = clienteRepository.buscarTodosConPlan();

        // Assert
        assertEquals(2, resultado.size());
        assertTrue(resultado.stream().allMatch(c -> "Mensual".equals(c.getPlan().getNombre())));
    }
}
