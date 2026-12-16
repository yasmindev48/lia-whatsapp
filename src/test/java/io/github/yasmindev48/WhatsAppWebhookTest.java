package io.github.yasmindev48;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes da leitura do que a Meta manda. Os JSONs aqui imitam os payloads de verdade
 * que vimos no painel "Verifique webhooks de teste" (com números de mentira).
 */
class WhatsAppWebhookTest {

    static final ObjectMapper json = new ObjectMapper();

    static final String MENSAGEM_DE_TEXTO = """
            {"object":"whatsapp_business_account","entry":[{"id":"111","changes":[{"value":{
              "messaging_product":"whatsapp",
              "metadata":{"display_phone_number":"15550000000","phone_number_id":"222"},
              "contacts":[{"profile":{"name":"Maria"},"wa_id":"557700000000"}],
              "messages":[{"from":"557700000000","id":"wamid.ABC","timestamp":"1796836399",
                           "text":{"body":"quero meu boleto"},"type":"text"}]},
              "field":"messages"}]}]}
            """;

    static final String AVISO_DE_ENTREGUE = """
            {"object":"whatsapp_business_account","entry":[{"id":"111","changes":[{"value":{
              "messaging_product":"whatsapp",
              "metadata":{"display_phone_number":"15550000000","phone_number_id":"222"},
              "statuses":[{"id":"wamid.XYZ","status":"delivered","recipient_id":"557700000000"}]},
              "field":"messages"}]}]}
            """;

    static final String FIGURINHA = """
            {"object":"whatsapp_business_account","entry":[{"id":"111","changes":[{"value":{
              "contacts":[{"profile":{"name":"Maria"},"wa_id":"557700000000"}],
              "messages":[{"from":"557700000000","id":"wamid.DEF","type":"sticker","sticker":{"id":"9"}}]},
              "field":"messages"}]}]}
            """;

    @Test
    void leMensagemDeTexto() {
        JsonNode corpo = json.readTree(MENSAGEM_DE_TEXTO);
        WhatsAppWebhook.MensagemRecebida mensagem = WhatsAppWebhook.extrairMensagem(corpo);

        assertEquals("wamid.ABC", mensagem.id());
        assertEquals("557700000000", mensagem.numero());
        assertEquals("Maria", mensagem.nomePerfil());
        assertEquals("quero meu boleto", mensagem.texto());
    }

    @Test
    void avisoDeEntregueNaoEMensagem() {
        assertNull(WhatsAppWebhook.extrairMensagem(json.readTree(AVISO_DE_ENTREGUE)));
    }

    @Test
    void figurinhaChegaSemTexto() {
        WhatsAppWebhook.MensagemRecebida mensagem = WhatsAppWebhook.extrairMensagem(json.readTree(FIGURINHA));

        assertEquals("557700000000", mensagem.numero());
        assertNull(mensagem.texto());
    }

    @Test
    void assinaturaCertaEAceita() throws Exception {
        byte[] corpo = MENSAGEM_DE_TEXTO.getBytes(StandardCharsets.UTF_8);
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec("segredo-de-teste".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String assinatura = "sha256=" + HexFormat.of().formatHex(hmac.doFinal(corpo));

        assertTrue(WhatsAppWebhook.assinaturaValida(corpo, assinatura, "segredo-de-teste"));
    }

    @Test
    void assinaturaErradaOuAusenteERecusada() {
        byte[] corpo = MENSAGEM_DE_TEXTO.getBytes(StandardCharsets.UTF_8);

        assertFalse(WhatsAppWebhook.assinaturaValida(corpo, "sha256=0000", "segredo-de-teste"));
        assertFalse(WhatsAppWebhook.assinaturaValida(corpo, null, "segredo-de-teste"));
    }
}
