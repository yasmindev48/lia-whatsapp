package io.github.yasmindev48;

// "import" = trazer ferramentas de outras biblioteca, igual ao Python
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;

public class Main {
    static void main() {
        ObjectMapper leitor = new ObjectMapper();

        InputStream arquivo = Main.class.getResourceAsStream("/exemplo.json");

        JsonNode dados = leitor.readTree(arquivo);

        String saudacao = dados.get("mensagens").get("saudacao").asString();

        IO.println(saudacao);

    }
}