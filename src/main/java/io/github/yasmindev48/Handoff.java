package io.github.yasmindev48;

/**
 * Regra de quando a Lía passa a conversa para um humano (igual ao handoff.py).
 */
public class Handoff {

    // Depois de quantas respostas não entendidas a Lía chama um humano
    public static final int LIMITE_TENTATIVAS = 2;

    // true = já errou demais, passa para humano / false = ainda tenta de novo
    public static boolean devePassarParaHumano(int tentativas) {
        return tentativas >= LIMITE_TENTATIVAS;
    }
}
