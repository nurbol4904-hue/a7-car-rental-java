package rental.service;

public final class VehicleUnavailableException extends Exception {
    private static final long serialVersionUID = 1L;

    public VehicleUnavailableException(String message) {
        super(message);
    }
}
