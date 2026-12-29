package ec.edu.espe.gimnasio_api.service;

import org.springframework.stereotype.Service;

@Service
public class MembresiaDescuentoService {

    public double calcularTotalConDescuento(double precioBase, String tipoPlan) {
        if (precioBase <= 0) {
            throw new IllegalArgumentException("El precio base debe ser mayor a cero");
        }
        if (tipoPlan.equalsIgnoreCase("ANUAL")) {
            return precioBase * 0.80;
        }
        if (tipoPlan.equalsIgnoreCase("SEMESTRAL")) {
            return precioBase * 0.90;
        }
        return precioBase;
    }
}