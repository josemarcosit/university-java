# ADR 002: SQLite e padrao Repository

## Status

Aceita.

## Contexto

Os dados precisam sobreviver ao reinicio do servidor e o armazenamento nao deve
forcar alteracoes nos servicos.

## Decisao

Usar o padrao Repository e SQLite por meio de implementacoes JDBC. Os repositorios
em memoria permanecem para testes e demonstracoes.

## Consequencias

- DIP e baixo acoplamento entre servicos e persistencia.
- SQLite oferece persistencia simples para uma aplicacao academica de processo unico.
- Operacoes criticas continuam protegidas por sincronizacao no servico e no banco.
