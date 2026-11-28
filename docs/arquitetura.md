# Arquitetura e UML

## Visao geral

O sistema utiliza arquitetura em camadas: apresentacao TCP, servicos de negocio,
dominio, persistencia por repositorios e banco SQLite.

```mermaid
flowchart TB
    C[Cliente TCP / Console] --> H[ConnectionHandler]
    H --> US[UserService]
    H --> LS[LaboratoryService]
    H --> CS[ComputerService]
    H --> RS[ReservationService]
    US --> UR[(UserRepository)]
    LS --> LR[(LaboratoryRepository)]
    CS --> CR[(ComputerRepository)]
    RS --> RR[(ReservationRepository)]
    UR --> DB[(SQLite)]
    LR --> DB
    CR --> DB
    RR --> DB
```

## Diagrama de classes simplificado

```mermaid
classDiagram
    User <|-- Student
    User <|-- Administrator
    Laboratory *-- Computer
    Student --> Reservation
    Computer --> Reservation

    class User {
        <<abstract>>
        UUID id
        String username
        String passwordHash
        Role role
    }
    class Student {
        String registrationNumber
    }
    class Administrator {
        String department
    }
    class Laboratory {
        UUID id
        String name
        String building
        String room
    }
    class Computer {
        UUID id
        String tag
        ComputerStatus status
    }
    class Reservation {
        UUID id
        LocalDateTime start
        LocalDateTime end
        ReservationStatus status
        boolean overlaps(...)
    }
```
