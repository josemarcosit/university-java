# ADR 001: Arquitetura em camadas

## Status

Aceita.

## Contexto

O sistema precisa evoluir de modelos em memoria para cliente-servidor,
persistencia SQLite e atendimento concorrente sem espalhar regras de negocio.

## Decisao

Adotar camadas de apresentacao, servicos, dominio e persistencia. A comunicacao
TCP conhece somente o protocolo e os servicos; os servicos dependem de interfaces
de repositorio.

## Consequencias

- Regras centralizadas e reutilizaveis.
- Implementacoes de persistencia podem ser substituidas.
- Os testes unitarios podem isolar cada camada.
