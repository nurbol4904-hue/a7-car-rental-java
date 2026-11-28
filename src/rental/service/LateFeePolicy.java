package rental.service;

@FunctionalInterface
public interface LateFeePolicy {
    long calculate(int dailyRate, long lateDays);
}
