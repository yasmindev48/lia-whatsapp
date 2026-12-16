package io.github.yasmindev48;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Testes do Fluxo: os mesmos 11 testes do tests/test_fluxo.py, traduzidos.
 * Rode com: mvn test   (ou clique no ▶ ao lado do nome da classe)
 */
class FluxoTest {

    // Os testes sempre usam o exemplo.json (nunca os dados reais da empresa)
    static final JsonNode dados = Fluxo.carregarDados("exemplo.json");

    @Test
    void zeroEncerra() {
        assertEquals(new Decisao("encerrar", null), Fluxo.decidirEscolha("0", dados));
    }

    @Test
    void tresVaiParaComercial() {
        assertEquals(new Decisao("comercial", null), Fluxo.decidirEscolha("3", dados));
    }

    @Test
    void numeroDoMenuEncaminhaParaOSetor() {
        assertEquals(new Decisao("encaminhar", "Financeiro"), Fluxo.decidirEscolha("2", dados));
    }

    @Test
    void seisOutrosAssuntosVaiParaOuvidoria() {
        assertEquals(new Decisao("encaminhar", "Ouvidoria"), Fluxo.decidirEscolha("6", dados));
    }

    @Test
    void textoQualquerNaoEntende() {
        assertEquals(new Decisao("nao_entendi", null), Fluxo.decidirEscolha("abc", dados));
    }

    @Test
    void comercialSalaoVaiParaConsultor() {
        assertEquals(new Decisao("encaminhar", "Consultor"), Fluxo.decidirComercial("1", dados));
    }

    @Test
    void comercialConsumidorVaiParaRepresentante() {
        assertEquals(new Decisao("encaminhar", "Representante comercial"), Fluxo.decidirComercial("2", dados));
    }

    @Test
    void comercialRespostaInvalidaVaiParaHumano() {
        assertEquals(new Decisao("passar_para_humano", "Comercial"), Fluxo.decidirComercial("abc", dados));
    }

    @Test
    void classificaBoletoComoFinanceiro() {
        assertEquals("2", Fluxo.classificarTexto("Quero a segunda via do BOLETO", dados));
    }

    @Test
    void classificaPedido() {
        assertEquals("1", Fluxo.classificarTexto("meu pedido não chegou", dados));
    }

    @Test
    void classificaReclamacaoComoOuvidoria() {
        assertEquals("5", Fluxo.classificarTexto("quero fazer uma reclamação", dados));
    }

    @Test
    void textoSemPalavraConhecidaNaoClassifica() {
        assertNull(Fluxo.classificarTexto("oi tudo bem", dados));
    }

    @Test
    void montaOMenuComUmaOpcaoPorLinha() {
        String menu = Fluxo.montarMenu(dados);
        assertEquals("1. Meu pedido", menu.lines().findFirst().orElse(""));
        assertEquals(7, menu.lines().count());
    }
}
