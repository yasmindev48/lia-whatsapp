package io.github.yasmindev48;

import tools.jackson.databind.JsonNode;

/**
 * Conversa com a Lía pelo terminal, sem WhatsApp (o antigo chat_terminal.py).
 * Usa exatamente a mesma Conversa do WhatsApp, então serve para testar o fluxo rapidinho.
 *
 * Para rodar no IntelliJ: abra este arquivo e clique no ▶ ao lado do main.
 */
public class ChatTerminal {

    public static void main(String[] args) {
        Config config = Config.carregar();
        JsonNode dados = Fluxo.carregarDados(config.get("ARQUIVO_DADOS", "exemplo.json"));
        conversar(dados);
    }

    static void conversar(JsonNode dados) {
        Conversa conversa = new Conversa();
        IO.println("(Digite qualquer coisa para começar, como se fosse o primeiro \"oi\" do cliente.)");

        while (true) {
            String texto = IO.readln("> ");
            Resposta resposta = conversa.responder(texto, dados);

            for (String mensagem : resposta.mensagens()) {
                IO.println(mensagem);
            }
            if (resposta.transferirPara() != null) {
                IO.println("🔔 [TRANSFERIR → " + resposta.transferirPara() + "]");
            }

            // A conversa no terminal acaba quando a Lía transfere ou encerra
            if (conversa.getEtapa() == Conversa.Etapa.TRANSFERIDA
                    || conversa.getEtapa() == Conversa.Etapa.ENCERRADA) {
                break;
            }
        }
    }
}
