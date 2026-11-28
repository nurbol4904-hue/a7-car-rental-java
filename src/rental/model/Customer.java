package rental.model;

public record Customer(String name) {
    public Customer {
        if (name == null || name.isBlank() || name.contains("\t")
                || name.contains("\n") || name.contains("\r")) {
            throw new IllegalArgumentException("Enter a customer name on one line without tabs.");
        }
        name = name.strip();
    }
}
