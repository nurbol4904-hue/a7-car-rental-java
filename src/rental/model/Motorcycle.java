package rental.model;

public final class Motorcycle extends Vehicle {
    public Motorcycle(int id, String model) {
        super(id, model);
    }

    @Override
    public String type() { return "Motorcycle"; }

    @Override
    public int dailyRate() { return 8_000; }
}
