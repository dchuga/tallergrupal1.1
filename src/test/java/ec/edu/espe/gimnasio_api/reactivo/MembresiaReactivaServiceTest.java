package ec.edu.espe.gimnasio_api.reactivo;

import ec.edu.espe.gimnasio_api.dto.MembresiaPorVencerDTO;
import ec.edu.espe.gimnasio_api.exception.RecursoNoEncontradoException;
import ec.edu.espe.gimnasio_api.repository.ClienteRepository;
import ec.edu.espe.gimnasio_api.service.ReporteMembresiaService;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MembresiaReactivaServiceTest {

    private final ClienteRepository clienteRepository = mock(ClienteRepository.class);
    private final ReporteMembresiaService reporteService = mock(ReporteMembresiaService.class);
    private final MembresiaReactivaService service =
            new MembresiaReactivaService(clienteRepository, reporteService);

    @Test
    void emiteLasAlertasEnOrdenYCompleta() {
        // Arrange
        LocalDate hoy = LocalDate.now();
        when(reporteService.listarPorVencer(30)).thenReturn(List.of(
                new MembresiaPorVencerDTO(1L, "Ana", "ana@mail.com", "Mensual", hoy.plusDays(2), 2),
                new MembresiaPorVencerDTO(2L, "Luis", "luis@mail.com", "Mensual", hoy.plusDays(5), 5)));

        // Act y Assert (tiempo virtual: no espera segundos reales)
        StepVerifier.withVirtualTime(() -> service.notificarPorVencer(30))
                .thenAwait(Duration.ofSeconds(3))
                .assertNext(e -> assertEquals("Ana", e.membresia().nombre()))
                .assertNext(e -> assertEquals("Luis", e.membresia().nombre()))
                .assertNext(e -> assertEquals("fin", e.tipo()))
                .verifyComplete();
    }

    @Test
    void emiteErrorSiElClienteNoExiste() {
        // Arrange
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        // Act y Assert
        StepVerifier.create(service.consultarVigencia(99L))
                .expectError(RecursoNoEncontradoException.class)
                .verify(Duration.ofSeconds(5));
    }
}