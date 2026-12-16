package io.github.yasmindev48;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes da conversa inteira, simulando um cliente mandando mensagens uma por uma.
 */
class ConversaTest {

    static final JsonNode dados = Fluxo.carregarDados("exemplo.json");

    // Atalho: cria uma conversa que já passou do "oi" e do nome (está no menu)
    private Conversa conversaNoMenu() {
        Conversa conversa = new Conversa();
        conversa.responder("oi", dados);
        conversa.responder("Maria", dados);
        return conversa;
    }

    @Test
    void primeiroOiCumprimentaEPedeONome() {
        Conversa conversa = new Conversa();
        Resposta resposta = conversa.responder("oi", dados);

        assertEquals(2, resposta.mensagens().size());
        assertTrue(resposta.mensagens().get(0).contains("Sou a Lía"));
        assertEquals("Como posso te chamar?", resposta.mensagens().get(1));
        assertEquals(Conversa.Etapa.NOME, conversa.getEtapa());
    }

    @Test
    void depoisDoNomeMostraOMenuComONome() {
        Conversa conversa = new Conversa();
        conversa.responder("oi", dados);
        Resposta resposta = conversa.responder("  Maria  ", dados);

        assertTrue(resposta.mensagens().get(0).contains("Olá, Maria!"));
        assertTrue(resposta.mensagens().get(1).startsWith("1. Meu pedido"));
        assertEquals("Maria", conversa.getNome());
        assertEquals(Conversa.Etapa.MENU, conversa.getEtapa());
    }

    @Test
    void nomeComecaComLetraMaiuscula() {
        assertEquals("Yasmin", Conversa.formatarNome("yasmin"));
        assertEquals("Maria Clara", Conversa.formatarNome("MARIA CLARA"));
        assertEquals("Ana da Silva", Conversa.formatarNome("ana da silva"));
        assertEquals("João dos Santos", Conversa.formatarNome("  joão   dos santos "));
    }

    @Test
    void respostaAoTudoBemNaoViraNome() {
        Conversa conversa = new Conversa();
        conversa.responder("oi", dados);
        Resposta resposta = conversa.responder("Tudo sim, e com você?", dados);

        assertEquals("Tudo ótimo, obrigada por perguntar!", resposta.mensagens().get(0));
        assertEquals("Como posso te chamar?", resposta.mensagens().get(1));
        assertEquals(Conversa.Etapa.NOME, conversa.getEtapa());

        // Depois ela recebe o nome normalmente
        conversa.responder("yasmin", dados);
        assertEquals("Yasmin", conversa.getNome());
    }

    @Test
    void cumprimentoENomeNaMesmaMensagem() {
        Conversa conversa = new Conversa();
        conversa.responder("Oi", dados);
        Resposta resposta = conversa.responder("Tudo ótimo e com vc\nYasmin", dados);

        assertEquals("Yasmin", conversa.getNome());
        assertEquals(Conversa.Etapa.MENU, conversa.getEtapa());
        assertEquals("Tudo ótimo, obrigada por perguntar!", resposta.mensagens().get(0));
        assertTrue(resposta.mensagens().get(1).contains("Olá, Yasmin!"));
    }

    @Test
    void achaONomeEmFrasesComuns() {
        assertEquals("Maria", Conversa.extrairNome("Oi, sou a Maria"));
        assertEquals("ana da silva", Conversa.extrairNome("Meu nome é ana da silva"));
        assertEquals("Yasmin", Conversa.extrairNome("Tudo bem! Me chamo Yasmin."));
        assertEquals(null, Conversa.extrairNome("Tudo sim, e com você?"));
    }

    @Test
    void reconheceCumprimentosMasNaoConfundeNomes() {
        assertTrue(Conversa.pareceCumprimento("tudo bem"));
        assertTrue(Conversa.pareceCumprimento("Bom dia!"));
        assertTrue(Conversa.pareceCumprimento("td sim"));
        assertFalse(Conversa.pareceCumprimento("Moisés"));
        assertFalse(Conversa.pareceCumprimento("Maria Clara"));
    }

    @Test
    void aApresentacaoUsaONomeAjeitado() {
        Conversa conversa = new Conversa();
        conversa.responder("oi", dados);
        Resposta resposta = conversa.responder("yasmin", dados);

        assertTrue(resposta.mensagens().get(0).contains("Olá, Yasmin!"));
    }

    @Test
    void numeroDoMenuTransfereParaOSetor() {
        Conversa conversa = conversaNoMenu();
        Resposta resposta = conversa.responder("2", dados);

        assertEquals("Financeiro", resposta.transferirPara());
        assertTrue(resposta.mensagens().get(0).contains("o setor Financeiro"));
        assertEquals(Conversa.Etapa.TRANSFERIDA, conversa.getEtapa());
    }

    @Test
    void palavraChaveTambemTransfere() {
        Conversa conversa = conversaNoMenu();
        Resposta resposta = conversa.responder("quero a segunda via do boleto", dados);

        assertEquals("Financeiro", resposta.transferirPara());
    }

    @Test
    void comercialPerguntaSeESalaoEEncaminhaParaConsultor() {
        Conversa conversa = conversaNoMenu();
        Resposta pergunta = conversa.responder("3", dados);
        assertTrue(pergunta.mensagens().get(0).contains("salão de beleza"));
        assertNull(pergunta.transferirPara());

        Resposta resposta = conversa.responder("1", dados);
        assertEquals("Consultor", resposta.transferirPara());
        assertTrue(resposta.mensagens().get(0).contains("um dos nossos consultores"));
    }

    @Test
    void comercialComRespostaInvalidaPassaParaHumano() {
        Conversa conversa = conversaNoMenu();
        conversa.responder("3", dados);
        Resposta resposta = conversa.responder("sei lá", dados);

        assertEquals("Comercial", resposta.transferirPara());
        assertTrue(resposta.mensagens().get(0).contains("pessoa da nossa equipe"));
    }

    @Test
    void duasRespostasNaoEntendidasPassamParaHumano() {
        Conversa conversa = conversaNoMenu();

        Resposta primeira = conversa.responder("xyz", dados);
        assertTrue(primeira.mensagens().get(0).contains("não entendi"));
        assertNull(primeira.transferirPara());

        Resposta segunda = conversa.responder("abc", dados);
        assertEquals("Comercial", segunda.transferirPara());
    }

    @Test
    void mensagemQueNaoETextoContaComoNaoEntendida() {
        Conversa conversa = conversaNoMenu();
        Resposta resposta = conversa.responder(null, dados);

        assertTrue(resposta.mensagens().get(0).contains("não entendi"));
    }

    @Test
    void zeroEncerraEUmaNovaMensagemRecomeca() {
        Conversa conversa = conversaNoMenu();
        Resposta despedida = conversa.responder("0", dados);
        assertTrue(despedida.mensagens().get(0).contains("Obrigada pelo contato, Maria!"));
        assertEquals(Conversa.Etapa.ENCERRADA, conversa.getEtapa());

        Resposta novo = conversa.responder("oi de novo", dados);
        assertTrue(novo.mensagens().get(0).contains("Sou a Lía"));
    }

    @Test
    void depoisDeTransferidaALiaFicaEmSilencio() {
        Conversa conversa = conversaNoMenu();
        conversa.responder("2", dados);

        Resposta resposta = conversa.responder("alô? alguém aí?", dados);
        assertTrue(resposta.mensagens().isEmpty());
    }

    @Test
    void transferidaRecomecaDepoisDeMuitasHoras() {
        Instant segunda = Instant.parse("2026-12-14T12:00:00Z");
        Conversa conversa = new Conversa();
        conversa.responder("oi", dados, segunda);
        conversa.responder("Maria", dados, segunda);
        conversa.responder("2", dados, segunda);

        Instant dozeHorasEUmMinutoDepois = segunda.plus(Duration.ofHours(12)).plusSeconds(60);
        Resposta resposta = conversa.responder("oi", dados, dozeHorasEUmMinutoDepois);
        assertTrue(resposta.mensagens().get(0).contains("Sou a Lía"));
    }
}
