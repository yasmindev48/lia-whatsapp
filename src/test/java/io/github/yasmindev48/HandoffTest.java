package io.github.yasmindev48;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes do Handoff: os mesmos 3 testes do tests/test_handoff.py.
 */
class HandoffTest {

    @Test
    void naoPassaComZeroTentativas() {
        assertFalse(Handoff.devePassarParaHumano(0));
    }

    @Test
    void naoPassaComUmaTentativa() {
        assertFalse(Handoff.devePassarParaHumano(1));
    }

    @Test
    void passaComDuasTentativas() {
        assertTrue(Handoff.devePassarParaHumano(2));
    }
}
