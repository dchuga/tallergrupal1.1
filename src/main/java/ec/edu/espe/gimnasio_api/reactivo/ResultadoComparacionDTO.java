package ec.edu.espe.gimnasio_api.reactivo;

public record ResultadoComparacionDTO(
        String estrategia,
        int tareas,
        long tiempoMs,
        int hilosUsados) {
}