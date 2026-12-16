package br.com.exemplo.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class PoliticaRetryTest {

    private final PoliticaRetry retry = new PoliticaRetry(3, Duration.ofSeconds(1));

    @Test
    void repeteErroDeServidor() {
        assertTrue(retry.deveRepetir(1, 503, false));
    }

    @Test
    void repeteErroDeRede() {
        assertTrue(retry.deveRepetir(1, null, true));
    }

    @Test
    void naoRepeteErroDeNegocio() {
        assertFalse(retry.deveRepetir(1, 422, false));
        assertFalse(retry.deveRepetir(1, 400, false));
    }

    @Test
    void respeitaLimiteDeTentativas() {
        assertFalse(retry.deveRepetir(3, 503, false));
    }

    @Test
    void backoffDobraACadaTentativa() {
        assertEquals(Duration.ofSeconds(1), retry.espera(1));
        assertEquals(Duration.ofSeconds(2), retry.espera(2));
        assertEquals(Duration.ofSeconds(4), retry.espera(3));
    }
}
