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
        // A Lía pergunta "Tudo bem?" na saudação, então a resposta pode vir com cumprimento,
        // com nome, ou com os dois ("Tudo ótimo e com vc" + "Yasmin" na mesma mensagem).
        String nomeEncontrado = extrairNome(texto);
        boolean cumprimentou = pareceCumprimento(texto);

        // Só cumprimento, sem nome: agradece e pergunta o nome de novo (continua na etapa NOME)
        if (nomeEncontrado == null) {
            return Resposta.so(mensagem(dados, "resposta_tudo_bem"), mensagem(dados, "pedir_nome"));
        }

        String cortado = nomeEncontrado.length() > TAMANHO_MAXIMO_NOME
                ? nomeEncontrado.substring(0, TAMANHO_MAXIMO_NOME) : nomeEncontrado;
        nome = formatarNome(cortado);
        etapa = Etapa.MENU;
        String apresentacao = mensagem(dados, "apresentar_menu").replace("{nome}", nome);
        if (cumprimentou) {
            // Respondeu o "tudo bem" e disse o nome: a Lía agradece antes de mostrar o menu
            return Resposta.so(mensagem(dados, "resposta_tudo_bem"), apresentacao, Fluxo.montarMenu(dados));
        }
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

    // Palavras que indicam que a resposta é um cumprimento, e não um nome
    private static final java.util.Set<String> PALAVRAS_DE_CUMPRIMENTO = java.util.Set.of(
            "tudo", "td", "bem", "bom", "boa", "dia", "tarde", "noite", "oi", "oie", "olá", "ola",
            "você", "voce", "vc", "obrigada", "obrigado", "sim", "ótimo", "otimo", "ótima", "otima",
            "tranquilo", "tranquila", "beleza", "blz", "joia");

    /**
     * true quando o texto parece um cumprimento ("Tudo sim, e com você?", "bom dia!")
     * e não um nome. Compara palavra por palavra, para não confundir nomes como "Moisés" (que tem "oi" dentro).
     */
    static boolean pareceCumprimento(String texto) {
        if (texto.contains("?")) {
            return true;
        }
        String limpo = texto.toLowerCase(java.util.Locale.of("pt", "BR")).replaceAll("[^\\p{L}\\s]", " ");
        for (String palavra : limpo.split("\\s+")) {
            if (PALAVRAS_DE_CUMPRIMENTO.contains(palavra)) {
                return true;
            }
        }
        return false;
    }

    // Começos de frase que não fazem parte do nome ("meu nome é Ana" → "Ana"). Os mais longos primeiro.
    private static final java.util.List<String> APRESENTACOES = java.util.List.of(
            "meu nome é ", "meu nome e ", "me chamo ", "aqui é a ", "aqui é o ", "aqui é ",
            "sou a ", "sou o ", "sou ");

    /**
     * Procura o nome dentro da mensagem. Separa em pedaços (linhas, vírgulas, pontos, ! e ?),
     * pula os pedaços que são cumprimento e devolve o último que sobrar.
     * Devolve null quando a mensagem só tem cumprimento.
     *   "Tudo ótimo e com vc\nYasmin" → "Yasmin" · "Oi, sou a Maria" → "Maria" · "Tudo sim, e você?" → null
     */
    static String extrairNome(String texto) {
        String nomeAchado = null;
        for (String pedaco : texto.split("[\\n,.!?;]+")) {
            String limpo = pedaco.strip();
            if (limpo.isEmpty() || pareceCumprimento(limpo)) {
                continue;
            }
            nomeAchado = tirarApresentacao(limpo);
        }
        return (nomeAchado == null || nomeAchado.isBlank()) ? null : nomeAchado;
    }

    // Tira "meu nome é", "me chamo", "sou a"... do começo
    private static String tirarApresentacao(String pedaco) {
        String minusculo = pedaco.toLowerCase(java.util.Locale.of("pt", "BR"));
        for (String inicio : APRESENTACOES) {
            if (minusculo.startsWith(inicio)) {
                return pedaco.substring(inicio.length()).strip();
            }
        }
        return pedaco;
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
