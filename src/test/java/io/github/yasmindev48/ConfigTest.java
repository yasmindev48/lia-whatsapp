package io.github.yasmindev48;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Testes da leitura do .env e dos parâmetros do webhook.
 */
class ConfigTest {

    @Test
    void leChavesEValoresIgnorandoComentariosELinhasVazias() {
        Map<String, String> valores = Config.lerLinhas(List.of(
                "# comentário",
                "",
                "PORTA=8000",
                "WHATSAPP_VERIFY_TOKEN = \"meu-token\"",
                "linha sem igual"));

        assertEquals("8000", valores.get("PORTA"));
        assertEquals("meu-token", valores.get("WHATSAPP_VERIFY_TOKEN"));
        assertFalse(valores.containsKey("linha sem igual"));
    }

    @Test
    void usaOPadraoQuandoAChaveNaoExiste() {
        Config config = new Config(Map.of("PORTA", ""));
        assertEquals("exemplo.json", config.get("CHAVE_QUE_NAO_EXISTE_NA_LIA", "exemplo.json"));
        assertEquals("8000", config.get("PORTA_QUE_NAO_EXISTE_NA_LIA", "8000"));
    }

    @Test
    void leOsParametrosDaVerificacaoDaMeta() {
        Map<String, String> parametros = Servidor.lerParametros(
                "hub.mode=subscribe&hub.verify_token=abc%20123&hub.challenge=999");

        assertEquals("subscribe", parametros.get("hub.mode"));
        assertEquals("abc 123", parametros.get("hub.verify_token"));
        assertEquals("999", parametros.get("hub.challenge"));
    }
}
