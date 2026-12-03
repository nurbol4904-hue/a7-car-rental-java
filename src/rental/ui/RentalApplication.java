package rental.ui;

import rental.model.Car;
import rental.model.Motorcycle;
import rental.model.Suv;
import rental.model.Truck;
import rental.repository.TsvRentalRepository;
import rental.service.RentalService;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

final class RentalApplication {
    private RentalApplication() {
    }

    static Path dataPath(String[] args) {
        return Path.of(args.length == 0 ? "data/rentals.tsv" : args[0]);
    }

    static RentalService service(TsvRentalRepository repository) throws IOException {
        return new RentalService(List.of(new Car(1, "Toyota Camry"),
                new Suv(2, "Hyundai Tucson"), new Truck(3, "Isuzu NPR"),
                new Motorcycle(4, "Honda CB500F")), repository);
    }
}
