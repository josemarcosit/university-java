# Testes do Protocolo Cliente-Servidor

Este documento registra os testes realizados para validar a comunicação TCP entre cliente e servidor, o tratamento de falhas, o controle de acesso e as limitações do protocolo.

## 1. Teste de conexão manual

### Objetivo
Verificar se o servidor aceita conexões TCP e interpreta corretamente os comandos do protocolo, independentemente da implementação do cliente oficial.

### Execução

1. Iniciar o servidor.
2. Abrir um terminal e executar:

**Linux/macOS:**
```bash
nc localhost 5001
```

**Windows:**
```bash
telnet localhost 5001
```

3. Digitar manualmente o comando:

```text
LOGIN ana.souza senha123
```

4. Observar a resposta enviada pelo servidor.

### Resultado esperado
O servidor deve receber o comando, interpretar seus parâmetros e retornar uma resposta de acordo com o protocolo implementado.

### O que este teste comprova?
Comprova a separação entre cliente e servidor: o servidor não depende da interface gráfica ou da implementação específica do cliente. Qualquer aplicação capaz de estabelecer uma conexão TCP e respeitar o protocolo pode se comunicar com ele.

### Resultado observado
- **Comando enviado:**
- **Resposta recebida:**
- **Conclusão:**

---

## 2. Cenário de falha: servidor desconectado

### Objetivo
Verificar como o cliente reage quando a conexão com o servidor é encerrada inesperadamente.

### Execução

1. Iniciar o servidor.
2. Conectar um cliente normalmente.
3. Com o cliente conectado, encerrar o servidor abruptamente.

**Linux/macOS:**
```bash
kill -9 <pid>
```

**Windows:**
```cmd
taskkill /F /PID <pid>
```

4. Tentar executar um comando pelo cliente.
5. Observar a mensagem exibida e a exceção gerada.

### Resultado esperado
O cliente deve identificar que a conexão foi encerrada e apresentar uma mensagem compreensível ao usuário, sem exibir um stack trace ou detalhes técnicos desnecessários.

### Tratamento de erro sugerido

```text
Não foi possível se comunicar com o servidor.
Verifique sua conexão e tente novamente.
```

### Resultado observado
- **Comportamento do cliente:**
- **Exceção identificada:**
- **Mensagem original:**
- **Mensagem após melhoria:**
- **Conclusão:**

---

## 3. Experimento: timeout de conexão

### Objetivo
Verificar como o cliente se comporta quando o servidor permanece conectado, mas não responde às solicitações dentro do tempo esperado.

### Execução

**Experimento A — Sem timeout**

1. Localizar a configuração `setSoTimeout()` no código.
2. Comentar temporariamente essa configuração.
3. Iniciar o servidor e conectar um cliente.
4. Pausar a execução do servidor.

**Linux/macOS:**
```bash
kill -STOP <pid>
```

5. Enviar um comando pelo cliente.
6. Observar se o cliente permanece aguardando indefinidamente.

Para retomar o servidor:

```bash
kill -CONT <pid>
```

No Windows, pode-se utilizar um breakpoint ou pausar temporariamente a thread responsável pelo atendimento da requisição.

**Experimento B — Com timeout**

1. Restaurar a configuração `setSoTimeout()`.
2. Repetir o procedimento anterior.
3. Observar o comportamento do cliente após o tempo limite.

### Resultado esperado

- **Sem timeout:** o cliente pode permanecer bloqueado aguardando uma resposta.
- **Com timeout:** o cliente deve interromper a espera e tratar a exceção `SocketTimeoutException`.

### Resultado observado
- **Tempo de espera sem timeout:**
- **Tempo de espera com timeout:**
- **Exceção identificada:**
- **Conclusão:**

---

## 4. Novo comando administrativo: SET_STATUS

### Objetivo
Implementar e testar um comando administrativo que permita alterar o estado de um laboratório.

### Definição do comando

```text
SET_STATUS <lab> <tag> <AVAILABLE|IN_USE|MAINTENANCE>
```

### Regra de autorização
O comando somente poderá ser executado por usuários com a função `ADMIN`.

Validação:

```java
if (currentUser.getRole() != Role.ADMIN) {
    return "ERROR UNAUTHORIZED";
}
```

### Exemplos de utilização

**Usuário administrador:**

```text
SET_STATUS LAB01 COMPUTERS IN_USE
```

Resposta esperada:

```text
OK
```

**Usuário comum:**

```text
SET_STATUS LAB01 COMPUTERS IN_USE
```

Resposta esperada:

```text
ERROR UNAUTHORIZED
```

### Casos de teste

| Caso | Usuário | Resultado esperado |
|---|---|---|
| 1 | ADMIN | Comando executado |
| 2 | USER | ERROR UNAUTHORIZED |
| 3 | ADMIN | Status atualizado |
| 4 | USER | Status permanece inalterado |

### Resultado observado
- **Teste com ADMIN:**
- **Teste com USER:**
- **Conclusão:**

**Observação:** Este comando passa a integrar oficialmente o protocolo utilizado pelo painel administrativo da Etapa 8.

---

## 5. Análise do protocolo: nomes com espaços

### Objetivo
Identificar uma limitação da versão atual do protocolo relacionada à separação dos parâmetros por espaços.

### Limitação identificada
Atualmente, os comandos utilizam espaços como delimitadores entre os parâmetros.

Exemplo:

```text
SET_STATUS Lab de Programação COMPUTERS AVAILABLE
```

O servidor não consegue identificar corretamente onde termina o nome do laboratório e onde começa o próximo parâmetro.

### Solução 1 — Protocolo textual
Utilizar aspas para delimitar parâmetros que possuem espaços.

Exemplo:

```text
SET_STATUS "Lab de Programação" COMPUTERS AVAILABLE
```

O servidor deverá implementar uma interpretação que reconheça parâmetros entre aspas.

Outra possibilidade seria utilizar um caractere delimitador especial com mecanismo de escape.

### Solução 2 — Protocolo binário
Substituir a separação simples por espaços por uma estrutura baseada em campos com tamanho definido.

Exemplo conceitual:

```text
[COMANDO_LENGTH]
[COMANDO]
[LAB_LENGTH]
[LAB]
[TAG_LENGTH]
[TAG]
[STATUS_LENGTH]
[STATUS]
```

Cada campo possui seu tamanho informado previamente, permitindo transmitir textos com espaços e outros caracteres sem ambiguidades.

### Conclusão
A versão 1 do protocolo mantém a separação por espaços por simplicidade de implementação. Entretanto, essa abordagem apresenta limitações para parâmetros textuais compostos.

**Classificação:** Limitação conhecida v1.

---

## 6. Análise de tráfego de rede com Wireshark

### Objetivo
Visualizar o estabelecimento e encerramento de uma conexão TCP entre cliente e servidor.

### Ferramenta
Wireshark.

### Execução

1. Instalar e abrir o Wireshark.
2. Selecionar a interface de rede utilizada.
3. Iniciar a captura de pacotes.
4. Aplicar o filtro:

```text
tcp.port == 5001
```

5. Iniciar o servidor e conectar um cliente.
6. Observar os pacotes responsáveis pelo estabelecimento da conexão.
7. Desconectar o cliente e observar o encerramento da conexão.

### Elementos a identificar

**Three-way handshake:**

1. SYN — cliente solicita o estabelecimento da conexão.
2. SYN-ACK — servidor aceita a solicitação.
3. ACK — cliente confirma o estabelecimento.

**Encerramento:**

Observar os pacotes FIN e ACK utilizados no encerramento normal da conexão TCP.

### Evidências

Adicionar uma captura de tela mostrando o handshake:

![Captura do Wireshark](../images/wireshark-handshake.png)

Adicionar uma captura de tela mostrando o encerramento:

![Encerramento TCP](../images/wireshark-fin.png)

### Resultado observado
- **Handshake identificado:**
- **Encerramento identificado:**
- **Conclusão:**

---

## 7. Conclusão geral

Os testes realizados permitem avaliar:

- A comunicação TCP independente da interface do cliente.
- A capacidade de recuperação do cliente diante de falhas do servidor.
- O comportamento da aplicação diante de operações bloqueantes e timeouts.
- O controle de acesso aos comandos administrativos.
- As limitações da estrutura atual do protocolo.
- O funcionamento do estabelecimento e encerramento de conexões TCP.

Os resultados registrados neste documento servem como evidência da validação técnica da comunicação cliente-servidor.