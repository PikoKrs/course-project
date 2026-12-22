package baggage;

/**
 * Пункт досмотра: проверка содержимого места багажа на предметы, запрещённые
 * к провозу в зарегистрированном багаже (сценарий 3).
 *
 * Реализует правила 5-6 (без успешного досмотра место не сортируется и не
 * загружается), 12 (переход в проблемный статус "снято с рейса"),
 * 13 (снятие пассажира снимает все его места с рейса) и
 * 14 (запрещённые к обороту предметы — изъятие и запрет переоформления).
 */
public class ScreeningPoint {
    private final String pointName;

    public ScreeningPoint(String pointName) {
        this.pointName = pointName;
    }

    /**
     * Досмотр места багажа. found == null — запрещённых предметов нет, досмотр
     * пройден; иначе место получает статус "на досмотре" с выявленным предметом,
     * а дальнейшие шаги выбираются по категории предмета.
     */
    public void inspect(Baggage piece, ProhibitedItem found) {
        if (piece.getStatus() != BaggageStatus.ACCEPTED) {
            throw new BaggageRuleException("правило 5: на досмотр принимается место в статусе \"принято\", текущий статус места "
                    + piece.getTagNumber() + ": " + piece.getStatus().description());
        }

        piece.markStatus(BaggageStatus.SCREENING);
        if (found == null) {
            piece.markScreeningPassed();
            System.out.println("[Досмотр] " + pointName + ": место багажа " + piece.getTagNumber()
                    + " проверено, запрещённых предметов нет, досмотр пройден");
            return;
        }

        piece.declareProhibitedItem(found);
        System.out.println("[Досмотр] " + pointName + ": в месте багажа " + piece.getTagNumber()
                + " обнаружен запрещённый предмет: " + found.label());

        if (found.getResolution() == ProhibitedItem.Resolution.REMOVABLE) {
            System.out.println("[Досмотр] Предмет допускается в ручной клади: пассажир может убрать его из места багажа,"
                    + " тогда место пройдёт повторный досмотр (сценарий 3, шаг 5а)");
        } else if (found.getResolution() == ProhibitedItem.Resolution.DANGEROUS) {
            System.out.println("[Досмотр] Опасный груз: место изымается до разбирательства (сценарий 3, шаг 5в)");
        } else {
            System.out.println("[Досмотр] Предмет запрещён к обороту: вызывается полиция, составляется протокол"
                    + " (сценарий 3, шаг 5г, правило 14)");
        }
    }

    /** Сценарий 3, шаг 5а: пассажир убрал предмет — место проходит повторный досмотр. */
    public void resolveRemoved(Baggage piece) {
        if (!piece.hasProhibitedItem()) {
            throw new BaggageRuleException("у места багажа " + piece.getTagNumber() + " нет выявленного запрещённого предмета");
        }

        piece.clearProhibitedItem();
        piece.markScreeningPassed();
        System.out.println("[Досмотр] Пассажир убрал предмет из места багажа " + piece.getTagNumber()
                + ": предмет перенесён в ручную кладь, повторный досмотр пройден (правило 6)");
    }

    /**
     * Сценарий 3, шаг 5б: пассажир не отзывается или отказывается устранить
     * нарушение. Место снимается с рейса, рейс отправляется без него.
     */
    public void resolveRefused(Baggage piece, Flight flight) {
        piece.markStatus(BaggageStatus.REMOVED);
        flight.removeBaggage(piece.getTagNumber());
        System.out.println("[Досмотр] Нарушение не устранено: место багажа " + piece.getTagNumber() + " снято с рейса "
                + flight.getNumber() + ", рейс отправляется без него (правила 6, 12)");

        Passenger passenger = piece.getOwner();
        if (passenger != null) {
            passenger.notifyPassenger("место багажа " + piece.getTagNumber() + " снято с рейса " + flight.getNumber()
                    + " из-за запрещённого предмета: " + piece.getProhibitedItem().label());
        }
    }

    /** Сценарий 3, шаг 5в: опасный груз — изъятие до разбирательства, снятие пассажира (правила 13, 12). */
    public void confiscateDangerous(Baggage piece, Flight flight) {
        piece.confiscate();
        Passenger passenger = piece.getOwner();
        // Правило 13: снятие пассажира снимает с рейса и само изымаемое место.
        int removed = flight.removePassengerBaggage(passenger);
        System.out.println("[Досмотр] Место багажа " + piece.getTagNumber() + " изъято до разбирательства; пассажир "
                + passenger.getName() + " снят с рейса " + flight.getNumber() + ", снято мест его багажа: " + removed
                + " (правила 13, 12)");
        passenger.notifyPassenger("вы сняты с рейса " + flight.getNumber()
                + ", все ваши места багажа сняты с рейса (обнаружен опасный груз)");
    }

    /** Сценарий 3, шаг 5г: запрещённый к обороту предмет — полиция, вещдок (правила 14, 13). */
    public void confiscateContraband(Baggage piece, Flight flight) {
        piece.confiscate();
        Passenger passenger = piece.getOwner();
        int removed = flight.removePassengerBaggage(passenger);
        System.out.println("[Досмотр] Вызвана полиция, составлен протокол: место багажа " + piece.getTagNumber()
                + " изъято как вещественное доказательство, пассажир снят с рейса, снято мест: " + removed
                + " (правила 14, 13)");
        System.out.println("[Досмотр] Переоформление места багажа " + piece.getTagNumber()
                + " на другой рейс невозможно до окончания разбирательства (правило 14)");
        passenger.notifyPassenger("по месту багажа " + piece.getTagNumber() + " составлен протокол, место изъято");
    }
}
