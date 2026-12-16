package io.github.yasmindev48;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lê as configurações do arquivo .env (igual ao python-dotenv + os.getenv do Python).
 *
 * Ordem de busca de cada configuração:
 *   1. variável de ambiente do sistema (usada quando a Lía roda num servidor na nuvem)
 *   2. arquivo .env na pasta do projeto (usado no seu PC)
 *   3. o valor padrão informado no código
 */
public class Config {

    private final Map<String, String> valoresDoArquivo;

    public Config(Map<String, String> valoresDoArquivo) {
        this.valoresDoArquivo = valoresDoArquivo;
    }

    // Lê o .env da pasta atual. Se ele não existir, segue só com as variáveis de ambiente.
    public static Config carregar() {
        Path arquivo = Path.of(".env");
        if (!Files.exists(arquivo)) {
            return new Config(Map.of());
        }
        try {
            return new Config(lerLinhas(Files.readAllLines(arquivo, StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new IllegalStateException("Não consegui ler o arquivo .env: " + e.getMessage(), e);
        }
    }

    // Transforma as linhas "CHAVE=valor" num dicionário. Ignora linhas vazias e comentários (#).
    static Map<String, String> lerLinhas(List<String> linhas) {
        Map<String, String> valores = new HashMap<>();
        for (String linha : linhas) {
            String limpa = linha.strip();
            if (limpa.isEmpty() || limpa.startsWith("#") || !limpa.contains("=")) {
                continue;   // "continue" = pula para a próxima linha
            }
            int posicaoDoIgual = limpa.indexOf('=');
            String chave = limpa.substring(0, posicaoDoIgual).strip();
            String valor = limpa.substring(posicaoDoIgual + 1).strip();
            // Tira aspas em volta, se tiver: CHAVE="valor" → valor
            if (valor.length() >= 2 && (valor.startsWith("\"") && valor.endsWith("\"")
                    || valor.startsWith("'") && valor.endsWith("'"))) {
                valor = valor.substring(1, valor.length() - 1);
            }
            valores.put(chave, valor);
        }
        return valores;
    }

    // Pega uma configuração; se não existir (ou estiver vazia), usa o padrão
    public String get(String chave, String padrao) {
        String doSistema = System.getenv(chave);
        if (doSistema != null && !doSistema.isBlank()) {
            return doSistema;
        }
        String doArquivo = valoresDoArquivo.get(chave);
        if (doArquivo != null && !doArquivo.isBlank()) {
            return doArquivo;
        }
        return padrao;
    }

    // Pega uma configuração obrigatória; se faltar, para o programa com uma mensagem clara
    public String obrigatoria(String chave) {
        String valor = get(chave, null);
        if (valor == null) {
            throw new IllegalStateException(
                    "Falta a configuração " + chave + " no arquivo .env (veja o .env.example).");
        }
        return valor;
    }
}
