package io.github.yasmindev48;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Escreve avisos no terminal com data e hora, para dar para acompanhar o que a Lía está fazendo.
 */
public class Log {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

    public static void info(String texto) {
        System.out.println("[" + LocalDateTime.now().format(FORMATO) + "] " + texto);
    }

    public static void erro(String texto) {
        System.err.println("[" + LocalDateTime.now().format(FORMATO) + "] ERRO: " + texto);
    }
}
