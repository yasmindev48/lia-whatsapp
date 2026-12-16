package io.github.yasmindev48;

import tools.jackson.databind.JsonNode;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Entende o que a Meta manda para o webhook (tradução do bot/whatsapp.py).
 */
public class WhatsAppWebhook {

    /**
     * Uma mensagem que chegou do cliente.
     * id         = identificador da mensagem (a Meta às vezes manda a mesma duas vezes)
     * numero     = o "from" do payload: SEMPRE responda para ele (resolve o problema do nono dígito)
     * nomePerfil = o nome que o cliente usa no WhatsApp
     * texto      = o que ele escreveu, ou null se não for texto (áudio, foto, figurinha...)
     */
    public record MensagemRecebida(String id, String numero, String nomePerfil, String texto) {
    }

    /**
     * Lê o JSON que chegou e devolve a mensagem do cliente.
     * Devolve null quando não é mensagem de cliente (por exemplo, os avisos de "entregue" e "lida").
     * O caminho é o mesmo do Python: entry[0].changes[0].value.messages[0]
     */
    public static MensagemRecebida extrairMensagem(JsonNode corpo) {
        // .path() é como o .get(), mas não quebra quando a chave não existe
        JsonNode valor = corpo.path("entry").path(0).path("changes").path(0).path("value");
        JsonNode mensagens = valor.path("messages");
        if (!mensagens.isArray() || mensagens.isEmpty()) {
            return null;
        }
        JsonNode mensagem = mensagens.path(0);
        String id = mensagem.path("id").asString();
        String numero = mensagem.path("from").asString();
        String nomePerfil = valor.path("contacts").path(0).path("profile").path("name").asString();

        String texto = null;
        if (mensagem.path("type").asString().equals("text")) {
            texto = mensagem.path("text").path("body").asString();
        }
        return new MensagemRecebida(id, numero, nomePerfil, texto);
    }

    /**
     * Confere se o aviso veio mesmo da Meta, e não de alguém se passando por ela.
     * A Meta assina cada aviso com o "Segredo do app" e manda a assinatura no cabeçalho
     * X-Hub-Signature-256, no formato "sha256=abc123...". A gente calcula a assinatura
     * de novo com o mesmo segredo: se bater, o aviso é verdadeiro.
     */
    public static boolean assinaturaValida(byte[] corpo, String cabecalho, String segredoDoApp) {
        if (cabecalho == null || !cabecalho.startsWith("sha256=")) {
            return false;
        }
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(segredoDoApp.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String esperada = HexFormat.of().formatHex(hmac.doFinal(corpo));
            String recebida = cabecalho.substring("sha256=".length());
            // Compara de um jeito que não "vaza" pistas pelo tempo de resposta
            return MessageDigest.isEqual(
                    esperada.getBytes(StandardCharsets.UTF_8),
                    recebida.toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            return false;
        }
    }
}
