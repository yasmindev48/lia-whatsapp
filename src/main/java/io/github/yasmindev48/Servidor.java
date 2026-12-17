package io.github.yasmindev48;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * O servidor da Lía: recebe os avisos da Meta e responde os clientes.
 * Tradução do servidor.py (que usava FastAPI). Aqui usamos o servidor que já vem no Java.
 *
 * Endereços:
 *   GET  /         → "A Lía está no ar!" (para conferir se está ligada)
 *   GET  /webhook  → verificação da Meta (o hub.challenge)
 *   POST /webhook  → mensagens dos clientes chegando
 */
public class Servidor {

    private final JsonNode dados;
    private final WhatsAppCliente whatsapp;
    private final String verifyToken;
    private final String segredoDoApp;   // pode ser null: aí a assinatura não é conferida

    private final ObjectMapper json = new ObjectMapper();

    // Uma ficha (Conversa) por número de telefone. "Concurrent" = aguenta várias mensagens ao mesmo tempo.
    private final Map<String, Conversa> conversas = new ConcurrentHashMap<>();

    // Ids das mensagens já respondidas (a Meta às vezes manda a mesma mensagem duas vezes)
    private final Set<String> mensagensJaRespondidas = ConcurrentHashMap.newKeySet();

    public Servidor(JsonNode dados, WhatsAppCliente whatsapp, String verifyToken, String segredoDoApp) {
        this.dados = dados;
        this.whatsapp = whatsapp;
        this.verifyToken = verifyToken;
        this.segredoDoApp = segredoDoApp;
    }

    public void iniciar(int porta) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        servidor.createContext("/", this::tratarInicio);
        servidor.createContext("/webhook", this::tratarWebhook);
        // Cada aviso que chega é atendido numa "linha de execução" leve e separada
        servidor.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        servidor.start();
        Log.info("A Lía está no ar em http://localhost:" + porta + " (Ctrl+C para desligar)");
    }

    // GET / → só para conferir se o servidor está ligado
    private void tratarInicio(HttpExchange troca) throws IOException {
        if (!troca.getRequestURI().getPath().equals("/")) {
            responder(troca, 404, "Não encontrado");
            return;
        }
        responder(troca, 200, "A Lía está no ar!");
    }

    private void tratarWebhook(HttpExchange troca) throws IOException {
        switch (troca.getRequestMethod()) {
            case "GET" -> verificarWebhook(troca);
            case "POST" -> receberAviso(troca);
            default -> responder(troca, 405, "Método não permitido");
        }
    }

    // GET /webhook → a Meta testa se o endereço é nosso, mandando o verify token
    private void verificarWebhook(HttpExchange troca) throws IOException {
        Map<String, String> parametros = lerParametros(troca.getRequestURI().getRawQuery());
        String modo = parametros.get("hub.mode");
        // .strip() tira espaços no começo e no fim (às vezes vêm junto quando o token é copiado e colado)
        String token = parametros.get("hub.verify_token");
        if (token != null) {
            token = token.strip();
        }
        String desafio = parametros.get("hub.challenge");

        if ("subscribe".equals(modo) && verifyToken != null && verifyToken.equals(token) && desafio != null) {
            Log.info("Webhook verificado pela Meta ✔");
            responder(troca, 200, desafio);
        } else {
            Log.erro("Tentativa de verificação com token errado.");
            responder(troca, 403, "Proibido");
        }
    }

    // POST /webhook → chegou um aviso da Meta (mensagem nova, ou "entregue"/"lida")
    private void receberAviso(HttpExchange troca) throws IOException {
        byte[] corpo = troca.getRequestBody().readAllBytes();

        if (segredoDoApp != null) {
            String assinatura = troca.getRequestHeaders().getFirst("X-Hub-Signature-256");
            if (!WhatsAppWebhook.assinaturaValida(corpo, assinatura, segredoDoApp)) {
                Log.erro("Aviso com assinatura inválida: ignorado (não veio da Meta).");
                responder(troca, 401, "Assinatura inválida");
                return;
            }
        }

        // Responde "recebido" para a Meta na hora. Se demorar, ela acha que falhou e manda de novo.
        responder(troca, 200, "ok");

        try {
            processar(json.readTree(corpo));
        } catch (RuntimeException e) {
            // Um erro numa mensagem não pode derrubar a Lía inteira
            Log.erro("Problema ao processar um aviso: " + e);
        }
    }

    // Decide a resposta e manda para o cliente
    void processar(JsonNode corpo) {
        WhatsAppWebhook.MensagemRecebida mensagem = WhatsAppWebhook.extrairMensagem(corpo);
        if (mensagem == null) {
            return;   // era só um aviso de "entregue" ou "lida"
        }
        if (!mensagensJaRespondidas.add(mensagem.id())) {
            return;   // essa mensagem já foi respondida antes
        }
        if (mensagensJaRespondidas.size() > 10_000) {
            mensagensJaRespondidas.clear();   // não deixa a lista crescer para sempre
        }

        String texto = mensagem.texto() == null ? "(mensagem que não é texto)" : mensagem.texto();
        Log.info("📩 " + mensagem.numero() + " (" + mensagem.nomePerfil() + "): " + texto);

        Conversa conversa = conversas.computeIfAbsent(mensagem.numero(), numero -> new Conversa());
        Resposta resposta;
        // "synchronized" = se chegarem duas mensagens do mesmo cliente juntas, uma espera a outra
        synchronized (conversa) {
            resposta = conversa.responder(mensagem.texto(), dados);
        }

        if (!resposta.mensagens().isEmpty()) {
            boolean enviou = whatsapp.enviarTexto(mensagem.numero(), resposta.textoUnico());
            if (enviou) {
                Log.info("💬 Lía → " + mensagem.numero() + ": " + resposta.textoUnico().replace("\n", " | "));
            }
        }
        if (resposta.transferirPara() != null) {
            Log.info("🔔 [TRANSFERIR → " + resposta.transferirPara() + "] Cliente: "
                    + conversa.getNome() + " (" + mensagem.numero() + ")");
        }
    }

    // Transforma "hub.mode=subscribe&hub.challenge=123" num dicionário
    static Map<String, String> lerParametros(String query) {
        Map<String, String> parametros = new HashMap<>();
        if (query == null || query.isEmpty()) {
            return parametros;
        }
        for (String par : query.split("&")) {
            int igual = par.indexOf('=');
            if (igual < 0) {
                continue;
            }
            String chave = URLDecoder.decode(par.substring(0, igual), StandardCharsets.UTF_8);
            String valor = URLDecoder.decode(par.substring(igual + 1), StandardCharsets.UTF_8);
            parametros.put(chave, valor);
        }
        return parametros;
    }

    // Manda uma resposta de texto simples e fecha a conexão
    private static void responder(HttpExchange troca, int status, String texto) throws IOException {
        byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        troca.sendResponseHeaders(status, bytes.length);
        try (OutputStream saida = troca.getResponseBody()) {
            saida.write(bytes);
        }
    }
}
