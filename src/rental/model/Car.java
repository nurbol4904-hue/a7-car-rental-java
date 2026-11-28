package rental.model;

public class Car extends Vehicle {
    public Car(int id, String model) {
        super(id, model);
    }

    @Override
    public String type() { return "Car"; }

    @Override
    public int dailyRate() { return 12_000; }
}
