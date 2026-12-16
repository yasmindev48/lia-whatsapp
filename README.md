# Lía — atendente virtual de WhatsApp

A Lía recebe o cliente no WhatsApp, pergunta o nome, mostra um menu e **encaminha a conversa para o setor certo**. Ela não vende e não resolve nada sozinha: só recebe e direciona.

Feito em **Java 25** com **Maven**, a biblioteca **Jackson** (JSON) e **JUnit** (testes). O servidor é o que já vem no próprio Java (`com.sun.net.httpserver`), sem framework.

---

## Como a conversa funciona

```
Cliente manda qualquer mensagem
  → Lía cumprimenta e pergunta o nome
  → Cliente responde o nome
  → Lía mostra o menu (1. Meu pedido, 2. Financeiro, 3. Comercial...)
  → Cliente escolhe:
       número do menu ou palavra-chave ("boleto") → transfere para o setor
       3 (Comercial)  → pergunta: salão de beleza ou uso pessoal? → transfere
       0              → despedida
       não entendeu 2 vezes → passa para uma pessoa do Comercial
```

Depois de transferida, a Lía **fica em silêncio** naquela conversa (quem responde é a equipe). Se o cliente voltar a escrever **12 horas** depois, ela começa um atendimento novo.

Os textos, o menu e as palavras-chave ficam no JSON (`src/main/resources/exemplo.json`), e não no código. Para mudar uma frase, mude o JSON.

---

## Os arquivos

| Arquivo | O que faz |
|---|---|
| `Main.java` | Ponto de partida: lê o `.env` e liga o servidor |
| `Servidor.java` | Recebe os avisos da Meta (`/webhook`) e responde os clientes |
| `Conversa.java` | A "ficha" de cada cliente: etapa, nome, tentativas |
| `Fluxo.java` | As regras: decidir a escolha do menu, o comercial, as palavras-chave |
| `Decisao.java` | O "pacotinho" com a ação e o setor |
| `Resposta.java` | O que a Lía responde: as mensagens e se houve transferência |
| `Handoff.java` | Quando passar para um humano (2 tentativas) |
| `WhatsAppWebhook.java` | Lê o JSON que a Meta manda e confere a assinatura |
| `WhatsAppCliente.java` | Envia as respostas pela API da Meta |
| `Config.java` | Lê o arquivo `.env` |
| `Log.java` | Escreve no terminal o que está acontecendo |
| `ChatTerminal.java` | Conversa com a Lía pelo terminal, sem WhatsApp |

---

## Rodar no seu computador

### 1. Testes automáticos
No terminal do IntelliJ:
```
mvn test
```
Tem que terminar com `BUILD SUCCESS` e `Tests run: 34, Failures: 0`.

### 2. Conversar pelo terminal (sem WhatsApp)
Abra `ChatTerminal.java` e clique no ▶ ao lado do `main`.

### 3. Ligar o servidor (WhatsApp)
1. Copie `.env.example` para `.env` e preencha (veja os comentários dentro dele).
2. Abra `Main.java` e clique no ▶.
3. Teste no navegador: http://localhost:8000 deve mostrar **"A Lía está no ar!"**.

### 4. Deixar a Meta chegar até o seu computador (ngrok)
A Meta precisa de um endereço público com `https`. O ngrok cria um "túnel" até o seu PC:
```
ngrok http 8000
```
Copie o endereço `https://....ngrok-free.app` que aparecer.

### 5. Configurar o webhook na Meta
No app da Meta → WhatsApp → Configuração:
- **URL de retorno de chamada:** `https://SEU-ENDERECO-NGROK/webhook`
- **Token de verificação:** o mesmo valor do `WHATSAPP_VERIFY_TOKEN` do `.env`
- Clique em **Verificar e salvar** e assine o campo **messages**.

Pronto: mande uma mensagem do celular cadastrado para o número de teste. No terminal aparecem as linhas 📩 (mensagem recebida), 💬 (resposta enviada) e 🔔 (transferência).

---

## Gerar o programa final

```
mvn package
```
Cria o arquivo `target/lia.jar` com tudo dentro. Para rodar em qualquer computador com Java 25:
```
java -jar lia.jar
```
(o `.env` precisa estar na mesma pasta de onde o comando é rodado.)

---

## Manter a Lía ativa

Para responder 24 horas, o programa precisa ficar ligado o tempo todo, num computador com internet e com um endereço `https` fixo.

| Opção | Vantagem | Cuidado |
|---|---|---|
| **Seu PC + ngrok** | grátis, bom para testes e demo | para quando o PC desliga; o endereço do ngrok gratuito pode mudar |
| **Servidor na nuvem** (uma máquina virtual, ou um serviço que roda o `lia.jar`) | fica ligado 24h, endereço fixo | tem custo mensal |

Em produção, ainda é preciso:
- um **token permanente** (o de teste expira em 24 horas): criado em um "usuário do sistema" no Gerenciador de Negócios da Meta;
- o **número oficial** ligado ao app (Etapa 2 da Meta);
- o `WHATSAPP_APP_SECRET` preenchido.

---

## Segurança

- O `.env` (tokens) e os dados reais da empresa **nunca** vão para o GitHub. Eles estão no `.gitignore`.
- Nunca coloque o token no código, em prints ou em mensagens.
- A Lía sempre responde para o número que vem no campo `from` da Meta. Isso evita o problema do nono dígito nos números brasileiros.
