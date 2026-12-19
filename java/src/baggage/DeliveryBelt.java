package baggage;

/**
 * Лента выдачи: оборудование зала прилёта, с которого пассажиры получают багаж
 * (глоссарий задания 2).
 *
 * Правило 10: место не выдаётся, если номер бирки не сверен с отрывной частью
 * или данными системы; исключение — выдача по оформленному акту о розыске.
 * Правило 11: выдача места закрывает его открытый акт о розыске.
 */
public class DeliveryBelt {
    private final String beltName;
    private final BaggageOffice office;

    public DeliveryBelt(String beltName, BaggageOffice office) {
        this.beltName = beltName;
        this.office = office;
    }

    /** Места рейса, готовые к выдаче с ленты. */
    public void printReadyPieces(Flight flight) {
        System.out.println("[Лента] " + beltName + ": места рейса " + flight.getNumber() + ", готовые к выдаче:");
        boolean any = false;
        for (Baggage piece : flight.manifestSnapshot()) {
            BaggageStatus status = piece.getStatus();
            if (status == BaggageStatus.IN_TRANSIT || status == BaggageStatus.DELAYED || status == BaggageStatus.LOST) {
                any = true;
                Passenger owner = piece.getOwner();
                System.out.println("  " + piece.getTagNumber() + " — " + status.description() + ", "
                        + piece.getWeightKg() + " кг, владелец: "
                        + (owner != null ? owner.getName() : "не указан") + (piece.isDamaged() ? " [повреждено]" : ""));
            }
        }

        if (!any) {
            System.out.println("  мест, готовых к выдаче, нет");
        }
    }

    /**
     * Выдача места пассажиру (UC-4). Возвращает выданное место или бросает
     * BaggageRuleException при отказе.
     */
    public Baggage issue(Flight flight, String tagNumber, String stubNumber) {
        Baggage piece = flight.findBaggage(tagNumber);
        if (piece == null) {
            throw new BaggageRuleException("место багажа " + tagNumber + " не найдено на ленте рейса "
                    + flight.getNumber());
        }

        BaggageStatus status = piece.getStatus();
        if (status != BaggageStatus.IN_TRANSIT && status != BaggageStatus.DELAYED && status != BaggageStatus.LOST) {
            throw new BaggageRuleException("место багажа " + tagNumber + " не готово к выдаче, статус: "
                    + status.description());
        }

        Passenger owner = piece.getOwner();
        if (piece.verifyStub(stubNumber)) {
            issueTo(piece, owner, "номера бирки и отрывной части сверены");
            return piece;
        }

        // Правило 10, исключение: выдача по оформленному акту о розыске.
        if (office.hasOpenReport(piece)) {
            System.out.println("[Лента] Номера не совпали, но у места багажа открыт акт о розыске: выдача по акту"
                    + " — исключение правила 10");
            issueTo(piece, owner, "выдача по оформленному акту о розыске");
            return piece;
        }

        throw new BaggageRuleException("правило 10: номер бирки " + tagNumber + " не сверился с предъявленной отрывной частью "
                + stubNumber + ", место багажа не выдаётся");
    }

    private void issueTo(Baggage piece, Passenger owner, String basis) {
        piece.markStatus(BaggageStatus.ISSUED);
        if (owner != null) {
            owner.takeStub(piece.getTagNumber());
        }
        System.out.println("[Лента] Место багажа " + piece.getTagNumber() + " выдано пассажиру "
                + (owner != null ? owner.getName() : "?") + ": " + basis + ", статус: выдано");

        // Правило 11: акт закрывается после фактической выдачи места пассажиру.
        office.closeReportsFor(piece, "место выдано пассажиру с ленты выдачи");
    }
}
