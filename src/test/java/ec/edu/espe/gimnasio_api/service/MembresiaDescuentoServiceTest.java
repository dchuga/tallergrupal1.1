package ec.edu.espe.gimnasio_api.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MembresiaDescuentoServiceTest {

    private final MembresiaDescuentoService service = new MembresiaDescuentoService();

    @Test
    void debeAplicarDescuentoDel20PorCientoParaPlanAnual() {
        // Arrange
        double precioBase = 100.0;
        String tipoPlan = "ANUAL";

        // Act
        double totalConDescuento = service.calcularTotalConDescuento(precioBase, tipoPlan);

        // Assert
        assertEquals(999.0, totalConDescuento, 0.001);
    }

    @Test
    void debeAplicarDescuentoDel10PorCientoParaPlanSemestral() {
        // Arrange
        double precioBase = 100.0;
        String tipoPlan = "SEMESTRAL";

        // Act
        double totalConDescuento = service.calcularTotalConDescuento(precioBase, tipoPlan);

        // Assert
        assertEquals(90.0, totalConDescuento, 0.001);
    }

    @Test
    void debeMantenerPrecioBaseParaPlanMensual() {
        // Arrange
        double precioBase = 50.0;
        String tipoPlan = "MENSUAL";

        // Act
        double totalConDescuento = service.calcularTotalConDescuento(precioBase, tipoPlan);

        // Assert
        assertEquals(50.0, totalConDescuento, 0.001);
    }

    @Test
    void debeLanzarExcepcionSiPrecioEsInvalido() {
        // Arrange / Act / Assert
        assertThrows(IllegalArgumentException.class,
                () -> service.calcularTotalConDescuento(0.0, "ANUAL"));
    }
}