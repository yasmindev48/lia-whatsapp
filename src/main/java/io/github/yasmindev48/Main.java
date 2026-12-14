package io.github.yasmindev48;

// "import" = trazer ferramentas de outras biblioteca, igual ao Python

import tools.jackson.databind.JsonNode;

public class Main {
    static void main() {
        JsonNode dados = Fluxo.carregarDados("exemplo.json");
        JsonNode mensagens = dados.get("mensagens");
        IO.println(mensagens.get("saudacao").asString());
        String nome = IO.readln(mensagens.get("pedir_nome").asString() + " ");
        IO.println(mensagens.get("apresentar_menu").asString().replace("{nome}", nome));
        for (var item : dados.get("menu").properties()) {
            IO.println(item.getKey() + ". " + item.getValue().get("nome").asString());
        }

    }

}