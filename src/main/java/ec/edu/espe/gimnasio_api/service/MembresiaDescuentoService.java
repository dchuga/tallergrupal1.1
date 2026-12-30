package ec.edu.espe.gimnasio_api.service;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class MembresiaDescuentoService {

    private static final double DESCUENTO_ANUAL = 0.20;
    private static final double DESCUENTO_SEMESTRAL = 0.10;
    private static final double SIN_DESCUENTO = 0.0;

    public double calcularTotalConDescuento(double precioBase, String tipoPlan) {
        validarEntradas(precioBase, tipoPlan);

        double descuento = switch (tipoPlan.trim().toUpperCase(Locale.ROOT)) {
            case "ANUAL" -> DESCUENTO_ANUAL;
            case "SEMESTRAL" -> DESCUENTO_SEMESTRAL;
            default -> SIN_DESCUENTO;
        };

        return precioBase * (1.0 - descuento);
    }

    private void validarEntradas(double precioBase, String tipoPlan) {
        if (precioBase <= 0) {
            throw new IllegalArgumentException("El precio base debe ser mayor a cero");
        }
        if (tipoPlan == null || tipoPlan.isBlank()) {
            throw new IllegalArgumentException("El tipo de plan no puede ser nulo ni vacio");
        }
    }
}