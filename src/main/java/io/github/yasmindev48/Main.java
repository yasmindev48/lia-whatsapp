package io.github.yasmindev48;

// "import" = trazer ferramentas de outras biblioteca, igual ao Python

import tools.jackson.databind.JsonNode;

public class Main {
    static void main() {
        JsonNode dados = Fluxo.carregarDados("exemplo.json");
        IO.println(Fluxo.decidirEscolha("0", dados));
        IO.println(Fluxo.decidirEscolha("2", dados));
        IO.println(Fluxo.decidirEscolha("3", dados));
        IO.println(Fluxo.decidirEscolha("abc", dados));
        IO.println(Fluxo.decidirComercial("1", dados));
        IO.println(Fluxo.decidirComercial("2", dados));
        IO.println(Fluxo.decidirComercial("9", dados));
        IO.println(Fluxo.classificarTexto("quero meu BOLETO", dados ));
        IO.println(Fluxo.classificarTexto("oi, tudo bem?", dados));

    }

}