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
}
