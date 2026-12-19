package baggage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Маршрут пассажира: последовательность рейсов от аэропорта отправления до
 * аэропорта назначения (глоссарий задания 2).
 *
 * Композиция Ticket -> Route: маршрут относится ровно к одному билету.
 * Сами рейсы созданы вне маршрута и используются маршрутами многих пассажиров,
 * поэтому Route -> Flight — агрегация.
 */
public class Route {
    private final List<Flight> flights;

    public Route(List<Flight> flights) {
        if (flights == null || flights.isEmpty()) {
            throw new BaggageRuleException("маршрут должен включать хотя бы один рейс");
        }

        this.flights = new ArrayList<>(flights);
    }

    /** Правило 8: место багажа назначается только на рейсы маршрута билета. */
    public boolean contains(Flight flight) {
        return flights.contains(flight);
    }

    public String getDeparture() {
        return flights.get(0).getFromAirport();
    }

    public String getDestination() {
        return flights.get(flights.size() - 1).getToAirport();
    }

    public List<Flight> getFlights() {
        return Collections.unmodifiableList(flights);
    }

    @Override
    public String toString() {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < flights.size(); i++) {
            if (i > 0) {
                line.append(" -> ");
            }
            line.append(flights.get(i).getNumber());
        }
        return line.toString();
    }
}
