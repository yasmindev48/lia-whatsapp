package io.github.yasmindev48;

/**
 * O "pacotinho" com a resposta do Fluxo: o que fazer (acao) e para qual setor.
 * No Python era a tupla: return "encaminhar", setor
 *
 * Ações possíveis: "encerrar", "comercial", "encaminhar", "nao_entendi", "passar_para_humano".
 * O setor é null (vazio) quando a ação não envolve setor.
 */
public record Decisao(String acao, String setor) {
}
