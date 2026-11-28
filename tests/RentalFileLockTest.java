import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

public class RentalFileLockTest {
    public static void main(String[] args) throws Exception {
        Path data = Path.of(args[0], "lock-test.tsv");
        ProcessBuilder session = new ProcessBuilder(
                "java", "-cp", "out", "rental.ui.ConsoleApp", data.toString()).redirectErrorStream(true);
        Process first = session.start();
        try (BufferedReader output = new BufferedReader(new InputStreamReader(
                first.getInputStream(), StandardCharsets.UTF_8))) {
            if (!"A7 Car Rental Service".equals(output.readLine())) {
                throw new AssertionError("First session failed to start.");
            }
            Process second = session.start();
            try {
                second.getOutputStream().close();
                if (!second.waitFor(10, TimeUnit.SECONDS) || second.exitValue() == 0) {
                    throw new AssertionError("Second session should fail while the first holds the lock.");
                }
                String message = new String(second.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                if (!message.contains("Rental data file is already in use.")) {
                    throw new AssertionError(message);
                }
            } finally {
                second.destroyForcibly();
            }
            first.getOutputStream().close();
            if (!first.waitFor(10, TimeUnit.SECONDS) || first.exitValue() != 0) {
                throw new AssertionError("First session failed to exit.");
            }
        } finally {
            first.destroyForcibly();
        }
        Process reopened = session.start();
        try {
            reopened.getOutputStream().close();
            if (!reopened.waitFor(10, TimeUnit.SECONDS) || reopened.exitValue() != 0) {
                throw new AssertionError("Rental data should be available again after the first session exits.");
            }
        } finally {
            reopened.destroyForcibly();
        }
    }
}
