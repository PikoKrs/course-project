package baggage;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Flight {
    private final String number;
    private final String fromAirport;
    private final String toAirport;
    private final int capacityPlaces;
    private final double maxTotalWeightKg;
    private boolean checkInClosed;
    private final List<Baggage> manifest;

    public Flight(String number, String fromAirport, String toAirport, int capacityPlaces, double maxTotalWeightKg) {
        this.number = number;
        this.fromAirport = fromAirport;
        this.toAirport = toAirport;
        this.capacityPlaces = capacityPlaces;
        this.maxTotalWeightKg = maxTotalWeightKg;
        this.checkInClosed = false;
        this.manifest = new ArrayList<>();
        System.out.println("[Рейс] Открыт рейс " + number + " (" + fromAirport + " -> " + toAirport
                + "): вместимость " + capacityPlaces + " мест, лимит веса " + maxTotalWeightKg + " кг");
    }

    public String getNumber() {
        return number;
    }

    public String getFromAirport() {
        return fromAirport;
    }

    public String getToAirport() {
        return toAirport;
    }

    public boolean isCheckInOpen() {
        return !checkInClosed;
    }

    public int loadedCount() {
        return manifest.size();
    }

    public void addBaggage(Baggage piece) {
        if (checkInClosed) {
            throw new CheckinClosedException(number);
        }

        if (loadedCount() >= capacityPlaces) {
            throw new FlightCapacityException(number,
                    "вместимость отсека исчерпана (назначено " + capacityPlaces + " мест)");
        }

        double newTotalWeight = loadedWeightKg() + piece.getWeightKg();
        if (newTotalWeight > maxTotalWeightKg) {
            throw new FlightCapacityException(number, "суммарный вес багажа " + newTotalWeight
                    + " кг превысил бы лимит " + maxTotalWeightKg + " кг");
        }

        manifest.add(piece);
        System.out.println("[Рейс] Место багажа " + piece.getTagNumber() + " назначено на рейс " + number + " (мест: "
                + manifest.size() + " из " + capacityPlaces + ", вес: " + newTotalWeight + " из " + maxTotalWeightKg
                + " кг)");
    }

    public boolean removeBaggage(String tagNumber) {
        Iterator<Baggage> iterator = manifest.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getTagNumber().equals(tagNumber)) {
                iterator.remove();
                System.out.println("[Рейс] Место багажа " + tagNumber + " снято с рейса " + number);
                return true;
            }
        }

        System.out.println("[Рейс] Место багажа " + tagNumber + " не найдено в манифесте рейса " + number);
        return false;
    }

    public void closeCheckIn() {
        if (checkInClosed) {
            System.out.println("[Рейс] Регистрация на рейс " + number + " уже закрыта");
            return;
        }

        checkInClosed = true;
        System.out.println("[Рейс] Регистрация на рейс " + number + " закрыта, приём багажа прекращён (правило 9)");
    }

    public void printManifest() {
        System.out.println("[Рейс] Манифест рейса " + number + " (" + fromAirport + " -> " + toAirport + "): мест "
                + manifest.size() + " из " + capacityPlaces);
        for (Baggage piece : manifest) {
            System.out.println("  " + piece);
        }
    }

    public void sortManifestByWeight() {
        System.out.println("[Рейс] Сортировка манифеста рейса " + number + " по весу перед загрузкой:");
        java.util.Collections.sort(manifest);
        for (Baggage piece : manifest) {
            System.out.println("  " + piece);
        }
    }

    public void loadManifest() {
        System.out.println("[Рейс] Загрузка манифеста рейса " + number + " в багажный отсек");
        for (Baggage piece : manifest) {
            BaggageStatus pieceStatus = piece.getStatus();
            if (pieceStatus.isProblem() || pieceStatus == BaggageStatus.IN_TRANSIT
                    || pieceStatus == BaggageStatus.ISSUED) {
                System.out.println("[Рейс] Место багажа " + piece.getTagNumber() + " пропущено: статус \""
                        + pieceStatus.description() + "\", в загрузку не идёт");
                continue;
            }

            if (pieceStatus.ordinal() < BaggageStatus.SORTED.ordinal()) {
                throw new NotClearedException(piece.getTagNumber());
            }

            piece.markStatus(BaggageStatus.LOADED);
            System.out.println("[Рейс] Место багажа " + piece.getTagNumber() + " загружено в отсек рейса " + number);
        }

        System.out.println("[Рейс] Загрузка манифеста рейса " + number + " завершена");
    }

    /**
     * Вылет рейса: загруженные места переходят в статус "в пути"; приём багажа
     * прекращается (правило 9). Места, досылаемые транзитом (уже "в пути"),
     * остаются в своём статусе.
     */
    public void depart() {
        if (!checkInClosed) {
            closeCheckIn();
        }

        int inFlight = 0;
        for (Baggage piece : manifest) {
            if (piece.getStatus() == BaggageStatus.LOADED) {
                piece.markStatus(BaggageStatus.IN_TRANSIT);
                inFlight++;
            } else if (piece.getStatus() == BaggageStatus.IN_TRANSIT) {
                inFlight++;
            }
        }

        System.out.println("[Рейс] Рейс " + number + " вылетел (" + fromAirport + " -> " + toAirport + "): в пути "
                + inFlight + " мест");
    }

    /** Прилёт рейса: выгруженные места поступают на ленту выдачи аэропорта назначения. */
    public void arrive() {
        int arrived = 0;
        for (Baggage piece : manifest) {
            if (piece.getStatus() == BaggageStatus.IN_TRANSIT) {
                arrived++;
            }
        }

        System.out.println("[Рейс] Рейс " + number + " прибыл в " + toAirport + ": мест поступило на ленту выдачи: "
                + arrived);
    }

    /**
     * Правило 13: при снятии пассажира с рейса все его места, назначенные на
     * этот рейс, снимаются вместе с ним. Возвращает число снятых мест.
     */
    public int removePassengerBaggage(Passenger passenger) {
        List<Baggage> removed = new ArrayList<>();
        for (Baggage piece : manifest) {
            if (passenger.equals(piece.getOwner()) && piece.getStatus() != BaggageStatus.REMOVED) {
                removed.add(piece);
            }
        }

        for (Baggage piece : removed) {
            piece.markStatus(BaggageStatus.REMOVED);
            manifest.remove(piece);
            System.out.println("[Рейс] Место багажа " + piece.getTagNumber() + " снято с рейса " + number
                    + " вместе с пассажиром (правило 13)");
        }
        return removed.size();
    }

    public void assign(Baggage piece, String ticketRoute) {
        if (!ticketRoute.contains(number)) {
            throw new NotOnRouteException(number, ticketRoute);
        }

        System.out.println("[Рейс] Место багажа " + piece.getTagNumber() + " следует по маршруту " + ticketRoute
                + ": рейс " + number + " входит в маршрут билета");
    }

    /** Перегрузка: поиск места в манифесте по номеру бирки. */
    public Baggage findBaggage(String tagNumber) {
        for (Baggage piece : manifest) {
            if (piece.getTagNumber().equals(tagNumber)) {
                return piece;
            }
        }
        return null;
    }

    /** Перегрузка: поиск первого места тяжелее заданного веса. */
    public Baggage findBaggage(double minWeightKg) {
        for (Baggage piece : manifest) {
            if (piece.getWeightKg() > minWeightKg) {
                return piece;
            }
        }
        return null;
    }

    /**
     * Пакетный доступ — ближайший аналог friend: метод без модификатора виден
     * всем классам пакета baggage. Доступ открывается не одной функции, как
     * friend в C++, а сразу всей группе классов пакета.
     */
    List<Baggage> manifestSnapshot() {
        return java.util.Collections.unmodifiableList(manifest);
    }

    private double loadedWeightKg() {
        double total = 0.0;
        for (Baggage piece : manifest) {
            total += piece.getWeightKg();
        }
        return total;
    }

    @Override
    public String toString() {
        return "Рейс " + number + " (" + fromAirport + " -> " + toAirport + "), мест в манифесте: " + manifest.size()
                + " из " + capacityPlaces;
    }
}
