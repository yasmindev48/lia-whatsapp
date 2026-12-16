package io.github.yasmindev48;

import tools.jackson.databind.JsonNode;

import java.io.IOException;

/**
 * Ponto de partida da Lía no WhatsApp: lê as configurações e liga o servidor.
 *
 * Para rodar no IntelliJ: clique no ▶ ao lado do main.
 * Para rodar no servidor:  java -jar lia.jar
 */
public class Main {

    public static void main(String[] args) throws IOException {
        Config config = Config.carregar();

        String arquivoDados = config.get("ARQUIVO_DADOS", "exemplo.json");
        JsonNode dados = Fluxo.carregarDados(arquivoDados);
        Log.info("Dados carregados de " + arquivoDados + " (" + dados.get("empresa").asString() + ")");

        WhatsAppCliente whatsapp = new WhatsAppCliente(
                config.obrigatoria("WHATSAPP_TOKEN"),
                config.obrigatoria("WHATSAPP_PHONE_NUMBER_ID"),
                config.get("WHATSAPP_API_VERSAO", "v27.0"));

        String segredoDoApp = config.get("WHATSAPP_APP_SECRET", null);
        if (segredoDoApp == null) {
            Log.info("Aviso: WHATSAPP_APP_SECRET não configurado; a assinatura da Meta não será conferida.");
        }

        Servidor servidor = new Servidor(
                dados,
                whatsapp,
                config.obrigatoria("WHATSAPP_VERIFY_TOKEN"),
                segredoDoApp);

        int porta = Integer.parseInt(config.get("PORTA", "8000"));
        servidor.iniciar(porta);
    }
}
