
# University Network System

Sistema de gerenciamento de laboratórios, computadores e reservas acadêmicas, desenvolvido com arquitetura Cliente-Servidor utilizando Java.

## 1. Visão geral do projeto

O **University Network System** é um sistema Cliente-Servidor desenvolvido para gerenciar a utilização dos computadores disponíveis nos laboratórios de uma universidade.

O sistema possui dois tipos de usuários:

- **Alunos:** podem consultar computadores disponíveis, realizar reservas, consultar suas reservas e cancelar reservas ativas.
- **Administradores:** podem cadastrar laboratórios, gerenciar computadores, alterar seus estados e monitorar a utilização do sistema.

A arquitetura prevê um servidor central capaz de atender múltiplos clientes simultaneamente, utilizando multithreading e Thread Pools nas etapas posteriores do desenvolvimento.

### Objetivos arquiteturais

Desde a primeira etapa, o projeto considera sua arquitetura final, preparando o código para execução concorrente.

Para isso, serão adotadas as seguintes decisões:

- Coleções isoladas por repositório.
- Serviços sem estado próprio (stateless).
- Regras de negócio centralizadas na camada de serviços.
- Separação entre domínio, persistência e apresentação.
- Uso de UUID como identificador das entidades.
- Interfaces de repositório para desacoplar os serviços das implementações de persistência.

## 2. Requisitos do sistema

### 2.1 Requisitos funcionais (RF)

| ID | Requisito | Prioridade |
|---|---|---|
| RF-01 | Cadastro de alunos (nome, username, senha e matrícula). | Alta |
| RF-02 | Cadastro de administradores. | Alta |
| RF-03 | Autenticação por username e senha. | Alta |
| RF-04 | Diferenciação de permissões entre alunos e administradores. | Alta |
| RF-05 | Cadastro de laboratórios (nome, prédio e sala). | Alta |
| RF-06 | Cadastro de computadores em um laboratório. | Alta |
| RF-07 | Alteração do estado de um computador (disponível, em uso ou manutenção). | Alta |
| RF-08 | Consulta de computadores disponíveis por laboratório. | Alta |
| RF-09 | Criação de reservas em intervalos de horário. | Alta |
| RF-10 | Rejeição de reservas de computadores indisponíveis. | Alta |
| RF-11 | Rejeição de reservas simultâneas com horários sobrepostos para o mesmo computador. | Alta |
| RF-12 | Cancelamento de reservas ativas pelo aluno. | Média |
| RF-13 | Consulta de reservas, alunos conectados e utilização dos laboratórios pelo administrador. | Média |

### 2.2 Requisitos não funcionais (RNF)

| ID | Requisito |
|---|---|
| RNF-01 | O servidor deve atender múltiplos clientes simultaneamente (Etapa 4 — Multithreading). |
| RNF-02 | As operações de reserva devem ser thread-safe (Etapa 5). |
| RNF-03 | Os dados devem persistir entre reinicializações do servidor (Etapa 6 — SQLite). |
| RNF-04 | Comunicação via TCP/IP com protocolo de mensagens documentado (Etapa 3). |
| RNF-05 | Testes automatizados para as regras de negócio críticas. |
| RNF-06 | Código seguindo princípios SOLID, com baixo acoplamento e alta coesão. |
| RNF-07 | Senhas nunca devem ser armazenadas em texto claro. |
| RNF-08 | Registro de logs de operações relevantes (Etapa 8). |

## 3. Casos de uso

O sistema possui dois atores principais: Aluno e Administrador.

### 3.1 Diagrama de casos de uso

```mermaid
flowchart TB
    Aluno[Aluno]
    Admin[Administrador]

    subgraph Sistema["University Network System"]
        direction TB

        subgraph A["Funcionalidades do Aluno"]
            UC1(Fazer login)
            UC2(Consultar computadores)
            UC3(Criar reserva)
            UC4(Cancelar reserva)
            UC5(Consultar reservas)
        end

        subgraph B["Funcionalidades do Administrador"]
            UC6(Cadastrar laboratório)
            UC7(Cadastrar computador)
            UC8(Alterar estado do computador)
            UC9(Consultar reservas)
            UC10(Monitorar conexões)
        end
    end

    Aluno --> UC1
    Aluno --> UC2
    Aluno --> UC3
    Aluno --> UC4
    Aluno --> UC5

    Admin --> UC1
    Admin --> UC6
    Admin --> UC7
    Admin --> UC8
    Admin --> UC9
    Admin --> UC10

    style Sistema fill:#fff,stroke:#888,stroke-width:1px
    style A fill:#fff,stroke:#ccc,stroke-width:1px
    style B fill:#fff,stroke:#ccc,stroke-width:1px
```

O diagrama deverá representar os seguintes atores e funcionalidades:

**Aluno:**

- Fazer login.
- Consultar computadores disponíveis.
- Criar reserva.
- Cancelar reserva.
- Consultar minhas reservas.

**Administrador:**

- Fazer login.
- Cadastrar laboratório.
- Cadastrar computador.
- Alterar estado do computador.
- Consultar todas as reservas.
- Monitorar conexões ativas.

### 3.2 Caso de uso detalhado — UC-03: Criar reserva

**Ator:** Aluno autenticado.

**Pré-condições:**

- O aluno deve estar autenticado.
- O computador deve existir no sistema.
- O computador deve estar disponível para reserva.

**Fluxo principal:**

1. O aluno informa o laboratório, o computador e o intervalo de horário desejado.
2. O sistema verifica a existência do computador.
3. O sistema verifica se o computador está disponível.
4. O sistema verifica se existem reservas ativas com horários sobrepostos.
5. Caso todas as condições sejam atendidas, o sistema registra a reserva.
6. O sistema confirma a operação ao aluno.

**Fluxos de exceção:**

- **2a:** Computador inexistente: o sistema rejeita a operação.
- **3a:** Computador em uso ou manutenção: o sistema rejeita a reserva.
- **4a:** Já existe uma reserva ativa com horário sobreposto: o sistema rejeita a reserva.

**Pós-condição:** Uma nova reserva com estado `ACTIVE` é registrada no sistema.

## 4. Modelagem de domínio (UML)

A modelagem utiliza orientação a objetos para representar as principais entidades do sistema.

### 4.1 Diagrama de classes

```mermaid
classDiagram
    class User {
        <<abstract>>
        -UUID id
        -String fullName
        -String username
        -String passwordHash
        -Role role
        +getFullName() String
        +getUsername() String
        +checkPassword(raw) boolean
    }
    class Student {
        -String registrationNumber
    }
    class Administrator {
        -String department
    }
    class Role {
        <<enumeration>>
        STUDENT
        ADMIN
    }
    class Laboratory {
        -UUID id
        -String name
        -String building
        -String room
        +addComputer(Computer) void
        +removeComputer(UUID) boolean
        +availableComputers() List~Computer~
    }
    class Computer {
        -UUID id
        -String tag
        -ComputerStatus status
        +isAvailable() boolean
        +changeStatus(ComputerStatus) void
    }
    class ComputerStatus {
        <<enumeration>>
        AVAILABLE
        IN_USE
        MAINTENANCE
    }
    class Reservation {
        -UUID id
        -LocalDateTime start
        -LocalDateTime end
        -ReservationStatus status
        +overlaps(start, end) boolean
        +cancel() void
        +isActive() boolean
    }
    class ReservationStatus {
        <<enumeration>>
        ACTIVE
        CANCELLED
        COMPLETED
    }

    User <|-- Student : herança
    User <|-- Administrator : herança
    User --> Role
    Laboratory *-- Computer : composição
    Reservation --> Student
    Reservation --> Computer
    Reservation --> ReservationStatus
    Computer --> ComputerStatus
```

O diagrama deverá apresentar as seguintes classes:

- **User (abstrata):** id, fullName, username, passwordHash e role.
- **Student:** herda de User e possui registrationNumber.
- **Administrator:** herda de User e possui department.
- **Laboratory:** id, name, building e room.
- **Computer:** id, tag e status.
- **Reservation:** id, start, end e status.

Também deverão ser representados os seguintes enums:

- `Role`: STUDENT e ADMIN.
- `ComputerStatus`: AVAILABLE, IN_USE e MAINTENANCE.
- `ReservationStatus`: ACTIVE, CANCELLED e COMPLETED.

**Relacionamentos importantes:**

- Herança entre User e Student.
- Herança entre User e Administrator.
- Composição entre Laboratory e Computer.
- Associação entre Student e Reservation.
- Associação entre Computer e Reservation.

### 4.2 Decisões de modelagem

**Herança — User abstrata**

A classe `User` concentra os atributos e comportamentos compartilhados entre alunos e administradores.

As classes `Student` e `Administrator` especializam essa estrutura, adicionando seus respectivos atributos e responsabilidades.

A classe abstrata impede a instanciação de um usuário genérico sem uma definição de tipo.

**Composição — Laboratory e Computer**

Um laboratório controla o ciclo de vida dos computadores associados a ele.

A relação de composição representa a dependência entre essas entidades: no modelo de domínio, um computador pertence a um laboratório e não deve ser gerenciado independentemente dele.

Os métodos `addComputer()` e `removeComputer()` controlam essa associação, evitando a exposição direta das coleções internas.

**UUID como identificador**

Todas as entidades principais utilizam UUID como identificador único.

Essa escolha evita a dependência de contadores sequenciais compartilhados, reduzindo pontos de contenção em cenários concorrentes.

Além disso, UUID facilita a identificação de entidades em sistemas distribuídos.

**Enums para representação de estados**

O projeto utiliza enums para representar estados e papéis:

- `Role`: STUDENT e ADMIN.
- `ComputerStatus`: AVAILABLE, IN_USE e MAINTENANCE.
- `ReservationStatus`: ACTIVE, CANCELLED e COMPLETED.

Essa abordagem evita o uso de valores booleanos ambíguos e facilita a manutenção das regras de negócio.

## 5. Arquitetura do sistema

O projeto utiliza uma arquitetura em camadas, separando responsabilidades para facilitar manutenção, testes e evolução.

### 5.1 Organização em camadas

```mermaid
flowchart TB
    P["`**APRESENTAÇÃO**<br/>(Etapa 2+: Cliente Console /<br/>Comunicação TCP)`"]

    S["`**SERVIÇOS**<br/>UserService<br/>LaboratoryService<br/>ComputerService<br/>ReservationService`"]

    D["`**DOMÍNIO**<br/>User • Student • Administrator<br/>Laboratory • Computer • Reservation`"]

    R["`**PERSISTÊNCIA**<br/>Interfaces de Repositório +<br/>Implementações em memória<br/>(Etapa 6: troca por SQLite)`"]

    P --> S
    S --> D
    S --> R

    style P fill:#e8f0fe,stroke:#6b8fc9,color:#1e293b
    style S fill:#e8f5e9,stroke:#75a982,color:#1e293b
    style D fill:#fff3e0,stroke:#d6a45d,color:#1e293b
    style R fill:#f3e8ff,stroke:#a78bca,color:#1e293b
```

A arquitetura será organizada em quatro camadas principais:

**1. Apresentação**

- Cliente Console.
- Comunicação via protocolo TCP nas etapas posteriores.

**2. Serviços**

- UserService.
- LaboratoryService.
- ComputerService.
- ReservationService.

Responsável por centralizar as regras de negócio.

**3. Domínio**

- User.
- Student.
- Administrator.
- Laboratory.
- Computer.
- Reservation.

Responsável pelas entidades e regras fundamentais do domínio.

**4. Persistência**

- Interfaces de repositório.
- Implementações em memória utilizando HashMap.
- Futura implementação com SQLite.

### 5.2 Padrão Repository

O projeto utiliza o padrão **Repository** para separar as regras de negócio da implementação de armazenamento.

Inicialmente, os dados serão armazenados em coleções em memória, utilizando `HashMap`.

Na Etapa 6, a persistência será substituída por SQLite, mantendo as interfaces dos repositórios e evitando alterações desnecessárias nos serviços.

Essa decisão aplica o princípio da Inversão de Dependência (DIP), um dos princípios SOLID.

**Exemplo conceitual:**

```java
public interface UserRepository {
    void save(User user);
    Optional<User> findById(UUID id);
    Optional<User> findByUsername(String username);
}
```

O serviço depende da abstração:

```java
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
}
```

Dessa maneira, o serviço não precisa conhecer se os dados estão sendo armazenados em memória ou em um banco de dados.

### 5.3 Preparação para concorrência

Como o sistema futuramente atenderá múltiplos clientes simultaneamente, algumas decisões são adotadas desde o início:

- Os serviços devem evitar armazenar estado específico de cada cliente.
- As coleções internas dos repositórios não devem ser expostas diretamente.
- As regras de negócio devem permanecer centralizadas.
- Operações críticas, principalmente reservas, deverão possuir mecanismos de sincronização.
- A implementação de persistência deverá considerar operações concorrentes.

A segurança de concorrência será implementada e validada nas etapas específicas do projeto.

## 6. Organização dos pacotes

| Pacote | Responsabilidade |
|---|---|
| `shared.model` | Entidades e modelos do domínio. |
| `shared.enums` | Enumerações utilizadas pelo sistema. |
| `shared.exception` | Exceções específicas do domínio. |
| `shared.util` | Utilitários compartilhados, como tratamento de senhas. |
| `persistence.repositories` | Contratos de acesso aos dados. |
| `persistence.repositories.memory` | Implementações dos repositórios em memória. |
| `services` | Regras de negócio e operações do sistema. |

**Decisão de organização:** os pacotes `model`, `enums`, `exception` e `util` foram agrupados em `shared`, enquanto as implementações em memória foram isoladas no subpacote `memory`.

Essa organização deixa explícita a diferença entre contratos de persistência e suas implementações.

## 7. Tecnologias e ferramentas

| Tecnologia | Utilização |
|---|---|
| Java | Linguagem principal do projeto. |
| Maven | Gerenciamento de dependências e build. |
| JUnit | Testes automatizados. |
| HashMap | Armazenamento inicial em memória. |
| SQLite | Persistência de dados na Etapa 6. |
| TCP/IP | Comunicação entre cliente e servidor. |
| Git | Controle de versão. |

## 8. Plano de desenvolvimento (Roadmap)

O projeto será desenvolvido incrementalmente, dividido em etapas.

| Etapa | Descrição | Objetivo |
|---|---|---|
| 1 | Modelagem e domínio | Criar entidades, enums, exceções e regras fundamentais. |
| 2 | Serviços e apresentação | Implementar serviços e interação inicial por console. |
| 3 | Comunicação TCP | Desenvolver o protocolo de comunicação Cliente-Servidor. |
| 4 | Multithreading | Permitir atendimento simultâneo utilizando Thread Pools. |
| 5 | Concorrência | Garantir operações thread-safe, principalmente nas reservas. |
| 6 | Persistência | Substituir os repositórios em memória por SQLite. |
| 7 | Integração e testes | Validar o funcionamento integrado e os cenários críticos. |
| 8 | Documentação e finalização | Consolidar documentação, UML, ADRs e logs. |

## 9. Segurança e integridade dos dados

O sistema deverá respeitar alguns princípios fundamentais:

- Senhas armazenadas exclusivamente em formato de hash seguro, utilizando algoritmo apropriado para senhas, como Argon2id ou BCrypt.
- Controle de permissões conforme o papel do usuário autenticado.
- Validação dos intervalos de horário das reservas.
- Impedimento de reservas duplicadas ou sobrepostas para o mesmo computador.
- Proteção das operações críticas contra condições de corrida(ou race condition).
- Registro de operações relevantes para auditoria.

### Regra de sobreposição de reservas

Uma reserva deve ser rejeitada quando existir outra reserva ativa para o mesmo computador cujo intervalo de horário seja conflitante.

Considerando os intervalos como semiabertos, a condição de sobreposição é:

```java
boolean overlaps(LocalDateTime newStart, LocalDateTime newEnd) {
    return newStart.isBefore(this.end)
        && newEnd.isAfter(this.start);
}
```

Essa abordagem permite reservas consecutivas, por exemplo, uma reserva que termina às 10h e outra que começa às 10h.

## 10. Como executar o projeto

O projeto utiliza Maven para gerenciamento e execução.

### Pré-requisitos

- JDK instalado (Java 17 ou superior recomendado).
- Maven instalado.
- Git instalado (opcional, para clonar o repositório).

### Clonar o repositório

```bash
git clone https://github.com/josemarcosit/university-java.git
cd university-java
```

### Compilar o projeto

```bash
mvn clean compile
```

### Executar os testes

```bash
mvn test
```

### Empacotar o projeto

```bash
mvn clean package
```

**Observação:** a execução da aplicação dependerá da implementação e configuração da classe `DemoApp.java` e do ponto de entrada definido no projeto.

## 11. Testes automatizados

Os testes devem validar principalmente as regras de negócio que podem comprometer a integridade dos dados.

Cenários prioritários:

- Cadastro de alunos e administradores.
- Autenticação com credenciais válidas e inválidas.
- Controle de permissões.
- Cadastro de laboratórios e computadores.
- Alteração do estado dos computadores.
- Criação de reservas válidas.
- Rejeição de reservas em computadores indisponíveis.
- Rejeição de reservas com horários sobrepostos.
- Cancelamento de reservas.
- Validação de reservas consecutivas.
- Comportamento correto em operações concorrentes.

## 12. Princípios de desenvolvimento

O desenvolvimento seguirá os princípios SOLID e boas práticas de orientação a objetos.

- **SRP (Single Responsibility Principle):** cada classe deve possuir uma responsabilidade bem definida.
- **OCP (Open/Closed Principle):** o sistema deve permitir extensões sem exigir modificações desnecessárias no código existente.
- **LSP (Liskov Substitution Principle):** subclasses devem poder substituir suas classes-base sem comprometer o comportamento esperado.
- **ISP (Interface Segregation Principle):** interfaces devem ser específicas e evitar contratos desnecessariamente extensos.
- **DIP (Dependency Inversion Principle):** serviços devem depender de abstrações, não de implementações concretas.

Também serão priorizados baixo acoplamento, alta coesão, encapsulamento e facilidade de testes.

## 13. Considerações finais

O University Network System foi planejado para evoluir de uma aplicação inicial em memória para um sistema Cliente-Servidor com persistência em banco de dados e suporte a múltiplos clientes simultâneos.

As decisões de modelagem e arquitetura adotadas desde a primeira etapa buscam evitar retrabalho nas fases seguintes.

A separação em camadas, o padrão Repository, o uso de UUID, a centralização das regras de negócio e a preparação para concorrência formam a base para uma aplicação organizada, extensível e de fácil manutenção.

---

**University Network System**

*Sistema de gerenciamento de laboratórios e reservas de computadores universitários.*
