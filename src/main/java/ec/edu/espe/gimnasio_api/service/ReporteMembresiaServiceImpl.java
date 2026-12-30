package ec.edu.espe.gimnasio_api.service;

import ec.edu.espe.gimnasio_api.dto.MembresiaPorVencerDTO;
import ec.edu.espe.gimnasio_api.dto.RankingAsistenciaDTO;
import ec.edu.espe.gimnasio_api.dto.ResumenPlanDTO;
import ec.edu.espe.gimnasio_api.entity.Asistencia;
import ec.edu.espe.gimnasio_api.entity.Cliente;
import ec.edu.espe.gimnasio_api.exception.ReglaNegocioException;
import ec.edu.espe.gimnasio_api.repository.AsistenciaRepository;
import ec.edu.espe.gimnasio_api.repository.ClienteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Unidad 2 - Programación funcional aplicada al caso del gimnasio (Grupo 11):
 * "membresías por vencer" y estadísticas de vigencia y asistencia.
 *
 * <p>Interfaces funcionales usadas y por qué:</p>
 * <ul>
 *   <li>{@link Predicate}: reglas de negocio que se pueden combinar (and/negate),
 *       por ejemplo "tiene plan activo" y "membresía vigente".</li>
 *   <li>{@link Function}: transformación de una entidad JPA a un DTO de salida, sin tocar la entidad.</li>
 *   <li>{@link Supplier}: entrega la fecha de "hoy". En producción es {@code LocalDate::now};
 *       en las pruebas se inyecta una fecha fija para que el resultado sea reproducible.</li>
 *   <li>{@link Comparator}: criterio de ordenamiento declarativo (y encadenable con thenComparing).</li>
 *   <li>{@link BinaryOperator}: suma de precios en la reducción ({@code BigDecimal::add}).</li>
 * </ul>
 *
 * <p>Las colecciones originales nunca se modifican: cada operación crea un Stream nuevo y
 * termina en {@code toList()}, que devuelve una lista inmutable.</p>
 */
@Service
@Transactional(readOnly = true)
public class ReporteMembresiaServiceImpl implements ReporteMembresiaService {

    private static final int MAX_DIAS = 90;
    private static final int MAX_LIMITE = 50;

    /** Regla: solo se avisa a clientes cuyo plan sigue activo. */
    private static final Predicate<Cliente> TIENE_PLAN_ACTIVO =
            cliente -> cliente.getPlan() != null && Boolean.TRUE.equals(cliente.getPlan().getActivo());

    /** Reducción: suma de montos de dinero. */
    private static final BinaryOperator<BigDecimal> SUMAR = BigDecimal::add;

    private final ClienteRepository clienteRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final Supplier<LocalDate> hoy;

    @Autowired
    public ReporteMembresiaServiceImpl(ClienteRepository clienteRepository,
                                       AsistenciaRepository asistenciaRepository) {
        this(clienteRepository, asistenciaRepository, LocalDate::now);
    }

    /** Constructor usado por las pruebas para fijar la fecha de "hoy". */
    ReporteMembresiaServiceImpl(ClienteRepository clienteRepository,
                                AsistenciaRepository asistenciaRepository,
                                Supplier<LocalDate> hoy) {
        this.clienteRepository = clienteRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.hoy = hoy;
    }

    /**
     * Operación 1 - filter + map + sorted.
     * <ul>
     *   <li>Origen: {@code ClienteRepository.buscarPorVencerEntre} (la BD filtra por fechas).</li>
     *   <li>Entrada: número de días hacia adelante (1 a 90).</li>
     *   <li>Transformación: filtra planes activos (Predicate), convierte a DTO calculando los días
     *       restantes (Function) y ordena por urgencia y nombre (Comparator).</li>
     *   <li>Salida: lista inmutable de {@link MembresiaPorVencerDTO}.</li>
     * </ul>
     */
    @Override
    public List<MembresiaPorVencerDTO> listarPorVencer(int dias) {
        validarRango("dias", dias, MAX_DIAS);
        LocalDate fechaHoy = hoy.get();

        Function<Cliente, MembresiaPorVencerDTO> aAlerta = cliente -> new MembresiaPorVencerDTO(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getEmail(),
                cliente.getPlan().getNombre(),
                cliente.getFechaVencimientoMembresia(),
                ChronoUnit.DAYS.between(fechaHoy, cliente.getFechaVencimientoMembresia()));

        Comparator<MembresiaPorVencerDTO> porUrgencia =
                Comparator.comparingLong(MembresiaPorVencerDTO::diasRestantes)
                        .thenComparing(MembresiaPorVencerDTO::nombre);

        return clienteRepository.buscarPorVencerEntre(fechaHoy, fechaHoy.plusDays(dias)).stream()
                .filter(TIENE_PLAN_ACTIVO)
                .map(aAlerta)
                .sorted(porUrgencia)
                .toList();
    }

    /**
     * Operación 2 - groupingBy + count + reduce.
     * <ul>
     *   <li>Origen: {@code ClienteRepository.buscarTodosConPlan}.</li>
     *   <li>Entrada: ninguna (usa la fecha de hoy para saber qué está vigente).</li>
     *   <li>Transformación: agrupa por nombre del plan, cuenta vigentes y vencidos con el
     *       Predicate "vigente" y su negación, y suma con reduce el precio de las membresías vigentes.</li>
     *   <li>Salida: lista inmutable de {@link ResumenPlanDTO}, del plan con más clientes al de menos.</li>
     * </ul>
     */
    @Override
    public List<ResumenPlanDTO> resumenPorPlan() {
        Predicate<Cliente> vigente = membresiaVigente(hoy.get());

        Map<String, List<Cliente>> clientesPorPlan = clienteRepository.buscarTodosConPlan().stream()
                .collect(Collectors.groupingBy(c -> c.getPlan().getNombre(), TreeMap::new, Collectors.toList()));

        return clientesPorPlan.entrySet().stream()
                .map(entrada -> {
                    List<Cliente> clientes = entrada.getValue();
                    long vigentes = clientes.stream().filter(vigente).count();
                    long vencidos = clientes.stream().filter(vigente.negate()).count();
                    BigDecimal ingresoVigente = clientes.stream()
                            .filter(vigente)
                            .map(c -> c.getPlan().getPrecio())
                            .reduce(BigDecimal.ZERO, SUMAR);
                    return new ResumenPlanDTO(entrada.getKey(), clientes.size(), vigentes, vencidos, ingresoVigente);
                })
                .sorted(Comparator.comparingLong(ResumenPlanDTO::totalClientes).reversed()
                        .thenComparing(ResumenPlanDTO::plan))
                .toList();
    }

    /**
     * Operación 3 - groupingBy + counting + sorted + limit.
     * <ul>
     *   <li>Origen: {@code AsistenciaRepository.buscarDesdeConCliente} (la BD filtra por fecha).</li>
     *   <li>Entrada: días hacia atrás (1 a 90) y cantidad de clientes a mostrar (1 a 50).</li>
     *   <li>Transformación: agrupa las asistencias por cliente, las cuenta, ordena de mayor a menor
     *       y se queda con los primeros {@code limite}.</li>
     *   <li>Salida: lista inmutable de {@link RankingAsistenciaDTO}.</li>
     * </ul>
     */
    @Override
    public List<RankingAsistenciaDTO> rankingAsistencias(int dias, int limite) {
        validarRango("dias", dias, MAX_DIAS);
        validarRango("limite", limite, MAX_LIMITE);
        LocalDateTime desde = hoy.get().minusDays(dias).atStartOfDay();

        Function<Asistencia, ClienteClave> porCliente =
                a -> new ClienteClave(a.getCliente().getId(), a.getCliente().getNombre());

        Map<ClienteClave, Long> conteo = asistenciaRepository.buscarDesdeConCliente(desde).stream()
                .collect(Collectors.groupingBy(porCliente, Collectors.counting()));

        return conteo.entrySet().stream()
                .map(e -> new RankingAsistenciaDTO(e.getKey().id(), e.getKey().nombre(), e.getValue()))
                .sorted(Comparator.comparingLong(RankingAsistenciaDTO::totalAsistencias).reversed()
                        .thenComparing(RankingAsistenciaDTO::nombre))
                .limit(limite)
                .toList();
    }

    // ---------- Métodos de apoyo ----------

    /** Regla: la membresía está vigente si vence hoy o después (devuelve un Predicate reutilizable). */
    private static Predicate<Cliente> membresiaVigente(LocalDate fechaHoy) {
        return cliente -> cliente.getFechaVencimientoMembresia() != null
                && !cliente.getFechaVencimientoMembresia().isBefore(fechaHoy);
    }

    private static void validarRango(String nombre, int valor, int maximo) {
        if (valor < 1 || valor > maximo) {
            throw new ReglaNegocioException("El parámetro '" + nombre + "' debe estar entre 1 y " + maximo);
        }
    }

    /** Clave de agrupación inmutable (los records implementan equals y hashCode). */
    private record ClienteClave(Long id, String nombre) {
    }
}
