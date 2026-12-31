package ec.edu.espe.gimnasio_api.reactivo;

import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/reactivo")
public class MembresiaReactivaController {

    private final MembresiaReactivaService service;

    public MembresiaReactivaController(MembresiaReactivaService service) {
        this.service = service;
    }

    @GetMapping("/membresias/{clienteId}")
    public Mono<VigenciaDTO> vigencia(@PathVariable Long clienteId) {
        return service.consultarVigencia(clienteId);
    }

    @GetMapping(value = "/membresias/por-vencer", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<EventoMembresiaDTO>> porVencer(
            @RequestParam(defaultValue = "30") int dias) {
        return service.notificarPorVencer(dias)
                .map(evento -> ServerSentEvent.builder(evento)
                        .event(evento.tipo())
                        .build());
    }

    @GetMapping("/comparacion")
    public Mono<List<ResultadoComparacionDTO>> comparacion(
            @RequestParam(defaultValue = "20") int tareas,
            @RequestParam(defaultValue = "200") long ms) {
        return service.comparar(tareas, ms);
    }
}