package baggage;

import java.util.ArrayList;
import java.util.List;

/**
 * Пассажир: лицо, следующее по билету; владелец сдаваемого багажа (глоссарий
 * задания 2). Имеет один билет, сдаёт несколько мест багажа, хранит отрывные
 * части бирок, получает уведомления по актам о розыске.
 *
 * Композиция Passenger -> Ticket: билет принадлежит ровно одному пассажиру и
 * создаётся вместе с ним. Связь с местами багажа — направленная ассоциация
 * 1 к 0..* (роль "владелец"): место хранит ссылку на пассажира, время жизни
 * мест с пассажиром не связано.
 */
public class Passenger {
    private final String name;
    private final String document;
    private final Ticket ticket;
    private final List<String> stubs = new ArrayList<>();

    public Passenger(String name, String document, String ticketNumber, List<Flight> routeFlights,
                     double maxWeightKg, double maxDimsSumCm) {
        this.name = name;
        this.document = document;
        this.ticket = new Ticket(ticketNumber, routeFlights, maxWeightKg, maxDimsSumCm);
        System.out.println("[Пассажир] Зарегистрирован пассажир " + name + " (документ " + document + "), билет "
                + ticketNumber);
    }

    public String getName() {
        return name;
    }

    public String getDocument() {
        return document;
    }

    public Ticket getTicket() {
        return ticket;
    }

    /** Правила 1 и 8: билет действителен для рейса, входящего в маршрут билета. */
    public boolean hasTicketFor(Flight flight) {
        return ticket.getRoute().contains(flight);
    }

    /** Пассажир получил отрывную часть бирки при регистрации (правило 10). */
    public void addStub(String tagNumber) {
        stubs.add(tagNumber);
        System.out.println("[Пассажир] " + name + ": получена отрывная часть бирки " + tagNumber);
    }

    public boolean hasStubFor(String tagNumber) {
        return stubs.contains(tagNumber);
    }

    /** Отрывная часть изымается при выдаче места (сверка выполнена). */
    public void takeStub(String tagNumber) {
        stubs.remove(tagNumber);
        System.out.println("[Пассажир] " + name + ": отрывная часть бирки " + tagNumber + " изъята при выдаче");
    }

    /** Уведомление пассажира (сценарии 3-5: снятие с рейса, задержка, акт). */
    public void notifyPassenger(String message) {
        System.out.println("[Уведомление] Пассажиру " + name + ": " + message);
    }

    public List<String> stubSnapshot() {
        return new ArrayList<>(stubs);
    }

    @Override
    public String toString() {
        return "Пассажир " + name + " (билет " + ticket.getNumber() + ", маршрут " + ticket.getRoute() + ")";
    }
}
