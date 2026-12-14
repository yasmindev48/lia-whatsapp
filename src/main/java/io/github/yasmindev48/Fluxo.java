package io.github.yasmindev48;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;

public class Fluxo {
    public static JsonNode carregarDados(String nomeArquivo) {
        ObjectMapper leitor = new ObjectMapper();
        InputStream arquivo = Fluxo.class.getResourceAsStream("/" + nomeArquivo);
        return leitor.readTree(arquivo);
    }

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

    public static Decisao decidirComercial(String resposta, JsonNode dados) {
        JsonNode opcoes = dados.get("comercial").get("opcoes");
        if (opcoes.has(resposta)) {
            String setor = opcoes.get(resposta).get("setor").asString();
            return new Decisao("encaminhar", setor);
        }
        return new Decisao("passar_para_humano", "Comercial");
    }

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
}
