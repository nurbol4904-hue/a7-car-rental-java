package rental.model;

public abstract class Vehicle implements Comparable<Vehicle> {
    private final int id;
    private final String model;

    protected Vehicle(int id, String model) {
        if (id < 1 || model == null || model.isBlank()) {
            throw new IllegalArgumentException("Vehicle needs a positive ID and a model.");
        }
        this.id = id;
        this.model = model;
    }

    public int id() { return id; }
    public String model() { return model; }

    public abstract String type();
    public abstract int dailyRate();

    @Override
    public int compareTo(Vehicle other) {
        return Integer.compare(id, other.id);
    }
}
