package io.github.yasmindev48;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;

/**
 * O "cérebro" da Lía: as regras que decidem o que fazer com cada resposta.
 * Tradução do bot/fluxo.py.
 */
public class Fluxo {

    // Lê um arquivo JSON da pasta resources e devolve os dados (igual ao carregar_dados do Python)
    public static JsonNode carregarDados(String nomeArquivo) {
        InputStream arquivo = Fluxo.class.getResourceAsStream("/" + nomeArquivo);
        if (arquivo == null) {
            throw new IllegalStateException(
                    "Não achei o arquivo '" + nomeArquivo + "' na pasta src/main/resources. "
                            + "Confira o ARQUIVO_DADOS no .env.");
        }
        ObjectMapper leitor = new ObjectMapper();
        return leitor.readTree(arquivo);
    }

    // Decide o que fazer com a opção do menu (igual ao decidir_escolha do Python)
    public static Decisao decidirEscolha(String escolha, JsonNode dados) {
        if (escolha.equals("0")) {
            return new Decisao("encerrar", null);
        }
        if (escolha.equals("3")) {
            return new Decisao("comercial", null);
        }
        if (dados.get("menu").has(escolha)) {
            String setor = dados.get("menu").get(escolha).get("setor").asString();
            return new Decisao("encaminhar", setor);
        }
        return new Decisao("nao_entendi", null);
    }

    // Decide para onde vai quem escolheu "Comercial" (igual ao decidir_comercial do Python)
    public static Decisao decidirComercial(String resposta, JsonNode dados) {
        JsonNode opcoes = dados.get("comercial").get("opcoes");
        if (opcoes.has(resposta)) {
            String setor = opcoes.get(resposta).get("setor").asString();
            return new Decisao("encaminhar", setor);
        }
        return new Decisao("passar_para_humano", "Comercial");
    }

    // Procura palavras-chave no texto e devolve a opção do menu (igual ao classificar_texto do Python)
    // Devolve null quando não acha nenhuma palavra-chave.
    public static String classificarTexto(String texto, JsonNode dados) {
        texto = texto.toLowerCase();
        for (var item : dados.get("palavras_chave").properties()) {
            String opcao = item.getKey();
            JsonNode palavras = item.getValue();
            for (JsonNode palavra : palavras) {
                if (texto.contains(palavra.asString())) {
                    return opcao;
                }
            }
        }
        return null;
    }

    // Monta o texto do menu: "1. Meu pedido", "2. Financeiro"... uma opção por linha
    public static String montarMenu(JsonNode dados) {
        StringBuilder menu = new StringBuilder();
        for (var item : dados.get("menu").properties()) {
            menu.append(item.getKey())
                    .append(". ")
                    .append(item.getValue().get("nome").asString())
                    .append("\n");
        }
        return menu.toString().trim();
    }

    // Monta as opções do comercial: "1. Salão de beleza", "2. Comprando para mim"
    public static String montarOpcoesComercial(JsonNode dados) {
        StringBuilder opcoes = new StringBuilder();
        for (var item : dados.get("comercial").get("opcoes").properties()) {
            opcoes.append(item.getKey())
                    .append(". ")
                    .append(item.getValue().get("nome").asString())
                    .append("\n");
        }
        return opcoes.toString().trim();
    }
}
