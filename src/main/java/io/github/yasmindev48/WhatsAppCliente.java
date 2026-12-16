package io.github.yasmindev48;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Manda as respostas da Lía para o cliente, pela API do WhatsApp (Cloud API da Meta).
 */
public class WhatsAppCliente {

    // O WhatsApp aceita no máximo 4096 caracteres por mensagem de texto
    private static final int TAMANHO_MAXIMO = 4096;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper json = new ObjectMapper();

    private final String token;
    private final String phoneNumberId;
    private final String versaoApi;

    public WhatsAppCliente(String token, String phoneNumberId, String versaoApi) {
        this.token = token;
        this.phoneNumberId = phoneNumberId;
        this.versaoApi = versaoApi;
    }

    /**
     * Envia um texto para o número. Devolve true se a Meta aceitou.
     * Se der erro, mostra no terminal o motivo completo que a Meta respondeu.
     */
    public boolean enviarTexto(String numero, String texto) {
        if (texto.length() > TAMANHO_MAXIMO) {
            texto = texto.substring(0, TAMANHO_MAXIMO);
        }
        // O corpo do pedido, no formato que a Meta pede:
        // {"messaging_product":"whatsapp","to":"557781331717","type":"text","text":{"body":"Olá!"}}
        String corpo = json.writeValueAsString(Map.of(
                "messaging_product", "whatsapp",
                "to", numero,
                "type", "text",
                "text", Map.of("body", texto)));

        HttpRequest pedido = HttpRequest.newBuilder()
                .uri(URI.create("https://graph.facebook.com/" + versaoApi + "/" + phoneNumberId + "/messages"))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build();

        try {
            HttpResponse<String> resposta = http.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() == 200) {
                return true;
            }
            Log.erro("A Meta recusou o envio para " + numero + " (código " + resposta.statusCode() + "): "
                    + resposta.body());
            return false;
        } catch (IOException e) {
            Log.erro("Falha de conexão ao enviar para " + numero + ": " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
