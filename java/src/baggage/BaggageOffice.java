package baggage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Бюро розыска багажа: оформляет и ведёт акты о розыске (сценарии 4-5),
 * организует досыл задержанных мест ближайшими рейсами.
 *
 * Композиция BaggageOffice -> LossReport: акты создаются бюро и хранятся в нём.
 */
public class BaggageOffice {
    private final List<LossReport> reports = new ArrayList<>();
    private int nextNumber = 1;

    /** Оформление акта. Правило 11: не более одного открытого акта на место. */
    public LossReport openReport(Baggage piece, LossReport.Kind kind, String reason) {
        for (LossReport report : reports) {
            if (report.isOpen() && report.getPiece().equals(piece)) {
                throw new BaggageRuleException("правило 11: у места багажа " + piece.getTagNumber()
                        + " уже есть открытый акт " + report.getNumber() + ", второй открытый акт недопустим");
            }
        }

        LossReport report = new LossReport(String.format("АКТ-26%04d", nextNumber), piece, kind, reason);
        nextNumber++;
        reports.add(report);
        System.out.println("[Розыск] Оформлен акт " + report.getNumber() + ": " + kind.description()
                + ", место багажа " + piece.getTagNumber() + " — " + reason);

        Passenger passenger = piece.getOwner();
        if (passenger != null) {
            passenger.notifyPassenger("по месту багажа " + piece.getTagNumber() + " оформлен акт "
                    + report.getNumber() + " (" + kind.description() + ")");
        }
        return report;
    }

    public boolean hasOpenReport(Baggage piece) {
        for (LossReport report : reports) {
            if (report.isOpen() && report.getPiece().equals(piece)) {
                return true;
            }
        }
        return false;
    }

    /** Правило 11: акт закрывается после фактической выдачи или доставки места. */
    public void closeReportsFor(Baggage piece, String resolution) {
        for (LossReport report : reports) {
            if (report.isOpen() && report.getPiece().equals(piece)) {
                report.close(resolution);
            }
        }
    }

    /**
     * Сценарий 4, шаг 5: задержанное место отправляется ближайшим рейсом в
     * аэропорт назначения. Правило 8 при регистрации здесь не применяется:
     * досыл выполняет перевозчик, поэтому проверяется лишь совпадение аэропорта
     * назначения маршрута (вместе с правилами 7 и 9 через addBaggage).
     */
    public void dispatchDelayed(Baggage piece, Flight courierFlight) {
        if (piece.getStatus() != BaggageStatus.DELAYED) {
            throw new BaggageRuleException("досыл возможен только для места в статусе \"задержано\", текущий статус места "
                    + piece.getTagNumber() + ": " + piece.getStatus().description());
        }

        Passenger passenger = piece.getOwner();
        String destination = passenger.getTicket().getRoute().getDestination();
        if (!courierFlight.getToAirport().equals(destination)) {
            throw new BaggageRuleException("рейс " + courierFlight.getNumber() + " следует в "
                    + courierFlight.getToAirport() + ", а не в аэропорт назначения маршрута " + destination);
        }

        if (!courierFlight.isCheckInOpen()) {
            throw new CheckinClosedException(courierFlight.getNumber());
        }

        courierFlight.addBaggage(piece);
        piece.markStatus(BaggageStatus.IN_TRANSIT);
        System.out.println("[Розыск] Задержанное место багажа " + piece.getTagNumber() + " отправлено ближайшим рейсом "
                + courierFlight.getNumber() + " в аэропорт назначения (сценарий 4, шаг 5)");
        if (passenger != null) {
            passenger.notifyPassenger("задержанное место багажа " + piece.getTagNumber() + " отправлено рейсом "
                    + courierFlight.getNumber());
        }
    }

    public List<LossReport> getReports() {
        return Collections.unmodifiableList(reports);
    }

    public boolean isEmpty() {
        return reports.isEmpty();
    }

    public void printAll() {
        System.out.println("[Розыск] Акты о розыске: " + reports.size());
        for (LossReport report : reports) {
            System.out.println("  " + report);
        }
    }
}
