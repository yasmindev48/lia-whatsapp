package io.github.yasmindev48;

import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;

/**
 * A "ficha" de um cliente: em que ponto a conversa está, o nome e as tentativas.
 * No WhatsApp cada mensagem chega separada, então a Lía consulta esta ficha
 * para saber o que responder. Cada número de telefone tem a sua própria Conversa.
 *
 * O caminho de uma conversa:
 *   INICIO → NOME → MENU → (COMERCIAL) → TRANSFERIDA ou ENCERRADA
 */
public class Conversa {

    // As etapas possíveis. "enum" = uma lista fechada de opções.
    public enum Etapa { INICIO, NOME, MENU, COMERCIAL, TRANSFERIDA, ENCERRADA }

    // Depois de transferida, a Lía fica quieta (quem responde é a equipe).
    // Se o cliente voltar a escrever depois deste tempo, ela começa um atendimento novo.
    public static final Duration TEMPO_PARA_RECOMECAR = Duration.ofHours(12);

    // Nomes muito compridos são cortados (evita textos enormes nas mensagens)
    private static final int TAMANHO_MAXIMO_NOME = 40;

    // "private" = só a própria Conversa mexe nesses campos
    private Etapa etapa = Etapa.INICIO;
    private String nome;
    private int tentativas = 0;
    private Instant ultimaMensagem = Instant.now();

    // "Getters": deixam os outros LEREM os campos, sem poder mudar
    public Etapa getEtapa() { return etapa; }
    public String getNome() { return nome; }

    // Versão usada no dia a dia: considera a hora atual
    public Resposta responder(String texto, JsonNode dados) {
        return responder(texto, dados, Instant.now());
    }

    /**
     * Recebe o que o cliente escreveu e devolve a resposta da Lía.
     * texto pode ser null quando o cliente manda algo que não é texto (áudio, foto, figurinha).
     * agora é a hora da mensagem (os testes usam horas "de mentira" aqui).
     */
    public Resposta responder(String texto, JsonNode dados, Instant agora) {
        // Atendimento terminado: uma mensagem nova começa tudo de novo
        if (etapa == Etapa.ENCERRADA) {
            recomecar();
        }
        // Conversa transferida: a equipe está cuidando, a Lía não se mete...
        if (etapa == Etapa.TRANSFERIDA) {
            Duration tempoParado = Duration.between(ultimaMensagem, agora);
            if (tempoParado.compareTo(TEMPO_PARA_RECOMECAR) < 0) {
                ultimaMensagem = agora;
                return Resposta.silencio();
            }
            // ...a não ser que o cliente volte bem depois: aí é um atendimento novo
            recomecar();
        }
        ultimaMensagem = agora;

        if (texto != null) {
            texto = texto.trim();
        }

        // "switch" = escolhe o caminho de acordo com a etapa (um if/elif mais organizado)
        return switch (etapa) {
            case INICIO -> iniciar(dados);
            case NOME -> receberNome(texto, dados);
            case MENU -> receberEscolhaDoMenu(texto, dados);
            case COMERCIAL -> receberRespostaDoComercial(texto, dados);
            // TRANSFERIDA e ENCERRADA já foram tratadas lá em cima
            default -> Resposta.silencio();
        };
    }

    // Primeira mensagem do cliente (qualquer uma, até um "oi"): cumprimenta e pergunta o nome
    private Resposta iniciar(JsonNode dados) {
        etapa = Etapa.NOME;
        return Resposta.so(mensagem(dados, "saudacao"), mensagem(dados, "pedir_nome"));
    }

    // O cliente respondeu o nome: guarda e mostra o menu
    private Resposta receberNome(String texto, JsonNode dados) {
        if (texto == null || texto.isBlank()) {
            return Resposta.so(mensagem(dados, "pedir_nome"));
        }
        String cortado = texto.length() > TAMANHO_MAXIMO_NOME ? texto.substring(0, TAMANHO_MAXIMO_NOME) : texto;
        nome = formatarNome(cortado);
        etapa = Etapa.MENU;
        String apresentacao = mensagem(dados, "apresentar_menu").replace("{nome}", nome);
        return Resposta.so(apresentacao, Fluxo.montarMenu(dados));
    }

    // O cliente respondeu o menu: decide com a ajuda do Fluxo
    private Resposta receberEscolhaDoMenu(String texto, JsonNode dados) {
        if (texto == null) {
            return naoEntendeu(dados);
        }
        String escolha = texto;
        Decisao decisao = Fluxo.decidirEscolha(escolha, dados);

        // Não entendeu o número? Procura uma palavra-chave (ex.: "boleto" → Financeiro)
        if (decisao.acao().equals("nao_entendi")) {
            String opcao = Fluxo.classificarTexto(escolha, dados);
            if (opcao != null) {
                escolha = opcao;
                decisao = Fluxo.decidirEscolha(escolha, dados);
            }
        }

        switch (decisao.acao()) {
            case "encerrar" -> {
                etapa = Etapa.ENCERRADA;
                return Resposta.so(mensagem(dados, "despedida").replace("{nome}", nome));
            }
            case "comercial" -> {
                etapa = Etapa.COMERCIAL;
                return Resposta.so(dados.get("comercial").get("pergunta").asString(),
                        Fluxo.montarOpcoesComercial(dados));
            }
            case "encaminhar" -> {
                String destino = dados.get("menu").get(escolha).get("destino").asString();
                return transferir(mensagem(dados, "transferindo").replace("{destino}", destino),
                        decisao.setor());
            }
            default -> {
                return naoEntendeu(dados);
            }
        }
    }

    // O cliente respondeu se tem salão ou se compra para uso pessoal
    private Resposta receberRespostaDoComercial(String texto, JsonNode dados) {
        String resposta = texto == null ? "" : texto;
        Decisao decisao = Fluxo.decidirComercial(resposta, dados);
        if (decisao.acao().equals("encaminhar")) {
            String destino = dados.get("comercial").get("opcoes").get(resposta).get("destino").asString();
            return transferir(mensagem(dados, "transferindo").replace("{destino}", destino),
                    decisao.setor());
        }
        return transferir(mensagem(dados, "passar_para_humano"), decisao.setor());
    }

    // Conta mais uma tentativa; na segunda, passa para um humano do Comercial
    private Resposta naoEntendeu(JsonNode dados) {
        tentativas++;
        if (Handoff.devePassarParaHumano(tentativas)) {
            return transferir(mensagem(dados, "passar_para_humano"), "Comercial");
        }
        return Resposta.so(mensagem(dados, "nao_entendi"));
    }

    // Marca a conversa como transferida e devolve a mensagem + o setor
    private Resposta transferir(String texto, String setor) {
        etapa = Etapa.TRANSFERIDA;
        return new Resposta(java.util.List.of(texto), setor);
    }

    // Zera a ficha para um atendimento novo
    private void recomecar() {
        etapa = Etapa.INICIO;
        nome = null;
        tentativas = 0;
    }

    // Partes de nome que ficam minúsculas no meio: "Ana da Silva", "João dos Santos"
    private static final java.util.Set<String> PARTICULAS = java.util.Set.of("da", "de", "do", "das", "dos", "e");

    /**
     * Ajeita o nome digitado: primeira letra de cada nome maiúscula, o resto minúscula.
     * "yasmin" → "Yasmin" · "MARIA CLARA" → "Maria Clara" · "ana da silva" → "Ana da Silva"
     */
    static String formatarNome(String texto) {
        java.util.Locale portugues = java.util.Locale.of("pt", "BR");
        String[] partes = texto.strip().split("\\s+");   // separa nos espaços (um ou mais)
        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < partes.length; i++) {
            String parte = partes[i].toLowerCase(portugues);
            boolean ficaMinuscula = i > 0 && PARTICULAS.contains(parte);
            if (!ficaMinuscula && !parte.isEmpty()) {
                parte = parte.substring(0, 1).toUpperCase(portugues) + parte.substring(1);
            }
            if (i > 0) {
                resultado.append(" ");
            }
            resultado.append(parte);
        }
        return resultado.toString();
    }

    // Atalho: pega um texto de "mensagens" no JSON
    private static String mensagem(JsonNode dados, String chave) {
        return dados.get("mensagens").get(chave).asString();
    }
}
