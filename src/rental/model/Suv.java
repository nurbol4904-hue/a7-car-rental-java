package rental.model;

public final class Suv extends Car {
    public Suv(int id, String model) {
        super(id, model);
    }

    @Override
    public String type() { return "SUV"; }

    @Override
    public int dailyRate() { return 18_000; }
}
