package rental.repository;

import java.io.IOException;
import java.util.List;

public interface Repository<T> {
    List<T> load() throws IOException;
    void save(List<T> records) throws IOException;
}
