package baggage;

/**
 * Стойка регистрации. Политики сбора за сверхнорматив сменяемы на ходу
 * (динамическое конфигурирование, ЛР5).
 *
 * Курсовой проект: полный приём места багажа от пассажира (сценарии 1-2) и
 * переоформление снятого места на другой рейс (UC-6). Проверяет правила
 * 1, 3, 4, 6, 8, 9, фиксирует оплату сбора в ведомости.
 */
public class CheckInDesk {
    private final String deskName;
    private FeePolicy feePolicy;
    private final BaggageNorm norm = new BaggageNorm();
    private final FeeLedger feeLedger;

    public CheckInDesk(String deskName) {
        this(deskName, null);
    }

    public CheckInDesk(String deskName, FeeLedger feeLedger) {
        this.deskName = deskName;
        this.feePolicy = new StandardFeePolicy();
        this.feeLedger = feeLedger;
        System.out.println("[Стойка] Открыта стойка регистрации " + deskName + ", политика сбора: " + feePolicy.name());
    }

    public void setFeePolicy(FeePolicy policy) {
        System.out.println("[Стойка] Стойка " + deskName + ": политика сбора сменилась \"" + feePolicy.name()
                + "\" -> \"" + policy.name() + "\"");
        this.feePolicy = policy;
    }

    public void registerPiece(Baggage piece) {
        double fee = feePolicy.feeFor(piece, norm);
        System.out.println("[Стойка] " + deskName + ": место багажа " + piece.getTagNumber() + " ("
                + piece.getWeightKg() + " кг), сбор по политике \"" + feePolicy.name() + "\": " + fee + " руб.");
    }

    /**
     * Полный приём места багажа на рейс (сценарий 1, шаги 2-4; сценарий 2).
     * payment == null при сборе больше нуля означает отказ пассажира от оплаты:
     * место не принимается и остаётся у пассажира (сценарий 2, шаг 5).
     */
    public void acceptPiece(Passenger passenger, Baggage piece, Flight flight, FeePayment payment) {
        // Правила 1 и 8: билет действителен, рейс входит в маршрут билета.
        if (!passenger.hasTicketFor(flight)) {
            throw new NotOnRouteException(flight.getNumber(), passenger.getTicket().getRoute().toString());
        }

        // Правило 9: приём багажа прекращается с закрытием регистрации.
        if (!flight.isCheckInOpen()) {
            throw new CheckinClosedException(flight.getNumber());
        }

        // Правило 3: норма провоза определяется тарифом билета пассажира.
        BaggageNorm ticketNorm = passenger.getTicket().getNorm();

        // Правило 4: предельный вес 32 кг не преодолевается доплатой — отказ до расчёта сбора.
        if (piece.getWeightKg() > ticketNorm.getAbsoluteMaxWeightKg()) {
            throw new OverweightException(piece.getWeightKg());
        }

        double fee = piece.excessFee(ticketNorm);

        if (fee > 0.0 && payment == null) {
            System.out.println("[Стойка] " + deskName + ": сбор за сверхнорматив " + fee + " руб. не оплачен, место багажа "
                    + piece.getTagNumber() + " не принимается и остаётся у пассажира (сценарий 2, шаг 5)");
            return;
        }

        // Правила 3-4: сверка с нормой тарифа, предельный вес 32 кг.
        piece.acceptAtCheckIn(ticketNorm);

        if (fee > 0.0) {
            System.out.println("[Стойка] " + deskName + ": оплата сбора принята: " + FeePaymentOps.describe(payment));
            if (feeLedger != null) {
                feeLedger.recordFee(piece.getTagNumber(), Rubles.ofRubles((long) fee));
            }
        }

        // Правило 1: место связывается с пассажиром и билетом.
        piece.setOwner(passenger);
        System.out.println("[Стойка] " + deskName + ": место багажа " + piece.getTagNumber() + " связано с пассажиром "
                + passenger.getName() + " (билет " + passenger.getTicket().getNumber() + ")");

        // Правило 7: число мест и суммарный вес не больше вместимости отсека.
        flight.addBaggage(piece);

        // Правило 10: отрывная часть бирки выдаётся пассажиру для сверки при выдаче.
        passenger.addStub(piece.getTagNumber());
        System.out.println("[Стойка] " + deskName + ": отрывная часть бирки " + piece.getTagNumber()
                + " выдана пассажиру, при выдаче выполняется сверка (правило 10)");
    }

    /**
     * UC-6: переоформление снятого с рейса места на другой рейс (сценарий 3,
     * шаг 5б). Изъятое место (правило 14) и место с неустранённым предметом
     * (правило 6) переоформлению не подлежат.
     */
    public void rebookPiece(Baggage piece, Flight newFlight) {
        if (piece.isConfiscated()) {
            throw new BaggageRuleException("правило 14: место багажа " + piece.getTagNumber()
                    + " изъято, переоформление на другой рейс невозможно до окончания разбирательства");
        }

        if (piece.getStatus() != BaggageStatus.REMOVED) {
            throw new BaggageRuleException("переоформить можно только место в статусе \"снято с рейса\", текущий статус места "
                    + piece.getTagNumber() + ": " + piece.getStatus().description());
        }

        if (piece.hasProhibitedItem()) {
            throw new BaggageRuleException("правило 6: место багажа " + piece.getTagNumber()
                    + " содержит неустранённый запрещённый предмет, переоформление невозможно");
        }

        Passenger passenger = piece.getOwner();
        if (!passenger.hasTicketFor(newFlight)) {
            throw new NotOnRouteException(newFlight.getNumber(), passenger.getTicket().getRoute().toString());
        }

        if (!newFlight.isCheckInOpen()) {
            throw new CheckinClosedException(newFlight.getNumber());
        }

        piece.markStatus(BaggageStatus.ACCEPTED);
        piece.resetScreening();
        newFlight.addBaggage(piece);
        System.out.println("[Стойка] " + deskName + ": место багажа " + piece.getTagNumber() + " переоформлено на рейс "
                + newFlight.getNumber() + ", назначен повторный досмотр (правила 5-6)");
    }
}
