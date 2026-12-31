package ec.edu.espe.gimnasio_api.reactivo;

import ec.edu.espe.gimnasio_api.dto.MembresiaPorVencerDTO;
import ec.edu.espe.gimnasio_api.entity.Cliente;
import ec.edu.espe.gimnasio_api.exception.RecursoNoEncontradoException;
import ec.edu.espe.gimnasio_api.exception.ReglaNegocioException;
import ec.edu.espe.gimnasio_api.repository.ClienteRepository;
import ec.edu.espe.gimnasio_api.service.ReporteMembresiaService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class MembresiaReactivaService {

    private final ClienteRepository clienteRepository;
    private final ReporteMembresiaService reporteService;

    public MembresiaReactivaService(ClienteRepository clienteRepository,
                                    ReporteMembresiaService reporteService) {
        this.clienteRepository = clienteRepository;
        this.reporteService = reporteService;
    }

    // JPA es bloqueante: se aisla en boundedElastic, pero no se vuelve no bloqueante
    public Mono<VigenciaDTO> consultarVigencia(Long clienteId) {
        return Mono.fromCallable(() -> clienteRepository.findById(clienteId)
                        .orElseThrow(() -> new RecursoNoEncontradoException(
                                "No existe un cliente con id " + clienteId)))
                .subscribeOn(Schedulers.boundedElastic())
                .map(this::aVigencia);
    }

    // Emite una alerta por segundo sin bloquear hilos durante la espera
    public Flux<EventoMembresiaDTO> notificarPorVencer(int dias) {
        return Mono.fromCallable(() -> reporteService.listarPorVencer(dias))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable)
                .delayElements(Duration.ofSeconds(1))
                .map(this::aEvento)
                .concatWith(Mono.fromSupplier(() -> new EventoMembresiaDTO(
                        "fin", "No hay mas alertas", null, OffsetDateTime.now())));
    }

    public Mono<List<ResultadoComparacionDTO>> comparar(int tareas, long ms) {
        if (tareas < 1 || tareas > 20 || ms < 10 || ms > 500) {
            return Mono.error(new ReglaNegocioException(
                    "Use tareas entre 1 y 20, y ms entre 10 y 500"));
        }

        Flux<String> secuencial = Mono.fromCallable(() -> {
                    for (int i = 0; i < tareas; i++) {
                        Thread.sleep(ms);
                    }
                    return Thread.currentThread().getName();
                })
                .subscribeOn(Schedulers.boundedElastic())
                .flux();

        Flux<String> concurrente = Flux.range(1, tareas)
                .flatMap(i -> Mono.fromCallable(() -> {
                            Thread.sleep(ms);
                            return Thread.currentThread().getName();
                        })
                        .subscribeOn(Schedulers.boundedElastic()));

        Flux<String> noBloqueante = Flux.range(1, tareas)
                .flatMap(i -> Mono.delay(Duration.ofMillis(ms))
                        .map(t -> Thread.currentThread().getName()));

        return Flux.concat(
                        medir("Bloqueante secuencial", tareas, secuencial),
                        medir("Bloqueante concurrente", tareas, concurrente),
                        medir("No bloqueante", tareas, noBloqueante))
                .collectList();
    }

    private Mono<ResultadoComparacionDTO> medir(String estrategia, int tareas, Flux<String> hilos) {
        return Mono.defer(() -> {
            long inicio = System.nanoTime();
            return hilos.distinct()
                    .count()
                    .map(cantidad -> new ResultadoComparacionDTO(
                            estrategia,
                            tareas,
                            (System.nanoTime() - inicio) / 1_000_000,
                            cantidad.intValue()));
        });
    }

    private VigenciaDTO aVigencia(Cliente cliente) {
        LocalDate hoy = LocalDate.now();
        LocalDate vence = cliente.getFechaVencimientoMembresia();
        boolean vigente = vence != null && !vence.isBefore(hoy);
        long dias = vigente ? ChronoUnit.DAYS.between(hoy, vence) : 0;
        return new VigenciaDTO(cliente.getId(), cliente.getNombre(), vence, vigente, dias,
                OffsetDateTime.now());
    }

    private EventoMembresiaDTO aEvento(MembresiaPorVencerDTO m) {
        return new EventoMembresiaDTO(
                "alerta",
                "La membresia de " + m.nombre() + " vence en " + m.diasRestantes() + " dias",
                m,
                OffsetDateTime.now());
    }
}