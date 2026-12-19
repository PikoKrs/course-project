package baggage;

import java.util.List;

/**
 * Билет: документ, дающий право на перевозку по маршруту; определяет тариф и
 * норму провоза (глоссарий задания 2).
 *
 * Композиции: Ticket -> Route (маршрут относится ровно к одному билету) и
 * Ticket -> BaggageNorm (норма провоза применяется ровно к одному билету).
 * Оба объекта создаются в конструкторе билета и вне его не используются.
 */
public class Ticket {
    private final String number;
    private final Route route;
    private final BaggageNorm norm;

    public Ticket(String number, List<Flight> routeFlights, double maxWeightKg, double maxDimsSumCm) {
        this.number = number;
        this.route = new Route(routeFlights);
        this.norm = new BaggageNorm(maxWeightKg, maxDimsSumCm, 32.0);
        System.out.println("[Билет] Оформлен билет " + number + ": маршрут " + route + ", " + norm);
    }

    public String getNumber() {
        return number;
    }

    public Route getRoute() {
        return route;
    }

    public BaggageNorm getNorm() {
        return norm;
    }
}
