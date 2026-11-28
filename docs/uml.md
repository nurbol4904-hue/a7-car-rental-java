# UML класс диаграммасы

[PDF нұсқасы](a7-uml.pdf)

```mermaid
classDiagram
    class Vehicle {
        <<abstract>>
        -int id
        -String model
        #Vehicle(int id, String model)
        +id() int
        +model() String
        +type()* String
        +dailyRate()* int
        +compareTo(Vehicle other) int
    }
    class Car {
        +type() String
        +dailyRate() int
    }
    class Suv {
        +type() String
        +dailyRate() int
    }
    class Truck {
        +type() String
        +dailyRate() int
    }
    class Motorcycle {
        +type() String
        +dailyRate() int
    }
    class Customer {
        -String name
        +name() String
    }
    class Rental {
        -int id
        -int vehicleId
        -Customer customer
        -LocalDate start
        -LocalDate due
        -int dailyRate
        -LocalDate returnedOn
        -long lateFee
        +isOpen() boolean
        +overlaps(LocalDate from, LocalDate to) boolean
        +baseCost() long
        +totalCost() long
        +finish(LocalDate date, long fee) Rental
    }
    class Repository~T~ {
        <<interface>>
        +load() List~T~
        +save(List~T~ records)
    }
    class TsvRentalRepository {
        -Path file
        +load() List~Rental~
        +save(List~Rental~ records)
    }
    class LateFeePolicy {
        <<interface>>
        +calculate(int dailyRate, long lateDays) long
    }
    class RentalService {
        -Map vehicles
        -Repository repository
        -List rentals
        +catalog() List~Vehicle~
        +available(LocalDate from, LocalDate to) List~Vehicle~
        +rent(int vehicleId, Customer customer, LocalDate from, LocalDate to) Rental
        +returnVehicle(int rentalId, LocalDate date) Rental
        +openRentals() List~Rental~
        +totalRevenue() long
    }
    class ConsoleApp {
        -RentalService service
        -Scanner input
        +main(String[] args)$
        -run()
    }
    class InvalidRentalPeriodException
    class VehicleUnavailableException

    Vehicle <|-- Car
    Car <|-- Suv
    Vehicle <|-- Truck
    Vehicle <|-- Motorcycle
    Comparable <|.. Vehicle
    Exception <|-- InvalidRentalPeriodException
    Exception <|-- VehicleUnavailableException
    Repository <|.. TsvRentalRepository
    ConsoleApp *-- "1" RentalService
    RentalService --> "1" Repository
    RentalService o-- "0..*" Vehicle
    RentalService o-- "0..*" Rental
    RentalService ..> LateFeePolicy
    RentalService ..> InvalidRentalPeriodException
    RentalService ..> VehicleUnavailableException
    Rental --> "1" Customer
    Rental ..> Vehicle : vehicleId
    TsvRentalRepository ..> Rental
```
