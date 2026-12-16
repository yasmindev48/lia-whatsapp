package io.github.yasmindev48;

import java.util.List;

/**
 * O que a Lía responde a uma mensagem do cliente.
 *
 * mensagens      = os textos que ela manda (pode ser uma lista vazia: aí ela fica em silêncio)
 * transferirPara = o setor para onde a conversa vai, ou null se não houve transferência
 */
public record Resposta(List<String> mensagens, String transferirPara) {

    // Atalho para criar uma resposta sem transferência
    public static Resposta so(String... mensagens) {
        return new Resposta(List.of(mensagens), null);
    }

    // Atalho para a Lía não responder nada
    public static Resposta silencio() {
        return new Resposta(List.of(), null);
    }

    // Junta todas as mensagens num texto só, separadas por uma linha em branco
    // (no WhatsApp a Lía manda tudo numa mensagem, para não chegar fora de ordem)
    public String textoUnico() {
        return String.join("\n\n", mensagens);
    }
}
