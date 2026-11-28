# Protocolo University Network System v1

## Transporte
- TCP/IP, porta padrao 5001 (configuravel por args).
- Cada mensagem = exatamente 1 linha terminada em \n (PrintWriter.println).
- Campos: separados por ';' | Registros: separados por '|'.

## Requisicoes (cliente -> servidor)
```text
LOGIN <username> <senha>
LIST_LABS
LIST_AVAILABLE <nomeLaboratorio>
RESERVE <nomeLaboratorio> <tagPc> <inicioISO> <fimISO>
MY_RESERVATIONS
SET_STATUS <nomeLaboratorio> <tagPc> <AVAILABLE|IN_USE|MAINTENANCE>
BYE
```

## Respostas (servidor -> cliente)
```text
OK <corpo opcional>
ERROR <CODIGO> <mensagem legivel>

Codigos de erro:
  BAD_REQUEST   comando malformado / argumentos invalidos
  UNAUTHORIZED  login necessario ou credenciais invalidas
  NOT_FOUND     laboratorio/computador nao existe
  UNAVAILABLE   computador em manutencao/em uso
  CONFLICT      regra de negocio violada (reserva sobreposta)
  INTERNAL      erro inesperado no servidor
```  

## Exemplo de sessão
```text
C: LOGIN ana.souza senha123
S: OK ROLE=STUDENT;NAME=Ana Souza
C: LIST_AVAILABLE Lab1
S: OK LAB01-PC01;AVAILABLE|LAB01-PC02;AVAILABLE
C: RESERVE Lab1 LAB01-PC01 2026-11-14T15:00 2026-11-14T17:00
S: OK RESERVATION_ID=<uuid>
C: RESERVE Lab1 LAB01-PC01 2026-11-14T16:00 2026-11-14T18:00
S: ERROR CONFLICT Conflito: ja existe reserva ativa para LAB01-PC01 nesse horario.
```