package rental.model;

public final class Truck extends Vehicle {
    public Truck(int id, String model) {
        super(id, model);
    }

    @Override
    public String type() { return "Truck"; }

    @Override
    public int dailyRate() { return 24_000; }
}
