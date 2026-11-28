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
```bash
LOGIN ana.souza senha123
```
- **Resposta recebida:**
```bash
OK ROLE=STUDENT;NAME=Ana Souza
```
- **Conclusão:**
```text
O teste demonstrou que o servidor conseguiu aceitar uma conexão TCP e interpretar corretamente o comando LOGIN enviado manualmente pelo terminal. A resposta recebida indica que a comunicação entre cliente e servidor ocorreu sem depender da aplicação oficial.

Dessa forma, foi possível comprovar a separação entre cliente e servidor, mostrando que qualquer aplicação capaz de estabelecer uma conexão TCP e respeitar o protocolo definido pode se comunicar com o servidor.
```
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
```text
[CLIENTE] ERRO de comunicacao: Connection reset
[CLIENTE] Encerrado.
```
- **Exceção identificada:**
```text
java.net.SocketException: Connection reset
```
- **Mensagem original:**
```text
Connection reset
```
- **Mensagem após melhoria:**
```text
Não foi possível se comunicar com o servidor.
Verifique sua conexão e tente novamente.
```
- **Conclusão:**
```text
O teste demonstrou que o cliente consegue identificar uma falha de comunicação quando o servidor é encerrado inesperadamente. Foi possível observar a ocorrência de uma exceção relacionada à conexão TCP.

Com a implementação do tratamento de erros, a aplicação passou a apresentar uma mensagem simples e compreensível ao usuário, evitando a exibição de informações técnicas desnecessárias.

Conclui-se que o tratamento adequado de exceções é importante para melhorar a usabilidade, a confiabilidade e a segurança da aplicação.
```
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
```text
O cliente permaneceu aguardando a resposta do servidor por tempo indeterminado, pois não havia um limite de espera configurado. Enquanto o servidor estava pausado, o cliente ficou bloqueado e não conseguiu concluir a solicitação.
```
- **Tempo de espera com timeout:**
```text
Após restaurar a configuração setSoTimeout(5000), o cliente aguardou aproximadamente 5 segundos pela resposta do servidor. Como não recebeu nenhuma resposta dentro desse período, a operação foi interrompida automaticamente.
```
- **Exceção identificada:**
```text
java.net.SocketTimeoutException: Read timed out
```
- **Conclusão:**
```text
O experimento demonstrou a importância de configurar um tempo limite de espera na comunicação entre cliente e servidor.

No primeiro teste, sem timeout, o cliente permaneceu bloqueado aguardando uma resposta, podendo prejudicar o funcionamento da aplicação.

No segundo teste, com timeout configurado para 5 segundos, o cliente conseguiu identificar que o servidor não respondeu dentro do tempo esperado, gerando a exceção SocketTimeoutException.

Conclui-se que a utilização de timeout melhora a confiabilidade e a capacidade de resposta da aplicação, evitando que o cliente fique aguardando indefinidamente por uma resposta do servidor.
```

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

Foi realizado o login com um usuário que possui a função ADMIN. Em seguida, foi enviado o comando:
```text
SET_STATUS LAB01 COMPUTERS IN_USE
```
Resposta recebida:
```text
OK
```
O servidor aceitou o comando e realizou a alteração do estado do laboratório LAB01, na categoria COMPUTERS, para IN_USE.
- **Teste com USER:**

Foi realizado o login com um usuário comum, sem permissões administrativas. Em seguida, foi enviado o mesmo comando:
```text
SET_STATUS LAB01 COMPUTERS IN_USE
```
Resposta recebida:
```text
ERROR UNAUTHORIZED Apenas administradores podem alterar status.
```
O servidor bloqueou a operação, impedindo que um usuário comum alterasse o estado do laboratório.

- **Conclusão:**
```text
O teste demonstrou que o comando administrativo SET_STATUS funciona corretamente, permitindo que apenas usuários com a função ADMIN alterem o estado dos laboratórios.

Foi possível verificar que usuários administradores conseguem executar a operação com sucesso, enquanto usuários comuns recebem a mensagem ERROR UNAUTHORIZED e não conseguem modificar o status.

Conclui-se que a implementação da regra de autorização é importante para garantir a segurança e o controle de acesso ao sistema, evitando alterações não autorizadas nas informações dos laboratórios.
```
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

1. Captura do Wireshark – Three-way handshake

![Captura do Wireshark](../images/wireshark-handshake.png)

2. Captura do Wireshark – Encerramento TCP

![Encerramento TCP](../images/wireshark-fin.png)

### Resultado observado
- **Handshake identificado:**

Sim. Foram identificados os três pacotes SYN, SYN-ACK e ACK, demonstrando que o estabelecimento da conexão TCP entre cliente e servidor ocorreu corretamente.

- **Encerramento identificado:**

Sim. Foram identificados os pacotes FIN e ACK, demonstrando o encerramento normal da conexão TCP entre as duas máquinas.

- **Conclusão:**

A atividade permitiu compreender, na prática, como funciona o estabelecimento e o encerramento de uma conexão TCP. Por meio do Wireshark, foi possível visualizar os pacotes SYN, SYN-ACK e ACK, responsáveis pelo three-way handshake, além dos pacotes FIN e ACK utilizados no encerramento da comunicação. Conclui-se que o Wireshark é uma ferramenta importante para analisar o tráfego de rede e compreender o funcionamento do protocolo TCP.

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