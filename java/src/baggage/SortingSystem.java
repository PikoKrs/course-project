package baggage;

public class SortingSystem {
    public void routeToLoading(Baggage piece) {
        if (!(piece instanceof Scannable)) {
            System.out.println("[Сортировка] Место багажа " + piece.getTagNumber()
                    + " не поддерживает Scannable: направляется на ручную обработку");
            return;
        }

        if (piece.getStatus().ordinal() >= BaggageStatus.SORTED.ordinal()) {
            System.out.println("[Сортировка] Место багажа " + piece.getTagNumber()
                    + " уже прошло сортировку, повторное направление не требуется");
            return;
        }

        Scannable scannable = (Scannable) piece;
        String barcode = scannable.scanBarcode();
        piece.markStatus(BaggageStatus.SORTED);
        System.out.println("[Сортировка] Место багажа " + barcode + " направлено к загрузке, статус: отсортировано");
    }

    public void routeBatchToLoading(java.util.List<Baggage> pieces) {
        System.out.println("[Сортировка] Начата обработка партии из " + pieces.size() + " мест багажа");
        for (Baggage piece : pieces) {
            routeToLoading(piece);
        }
    }

    /**
     * Курсовой проект: направление всех мест рейса к загрузке (UC-2/UC-3).
     * Правило 5: в сортировку попадают только места, прошедшие досмотр.
     * Места без Scannable сортируются вручную и тоже получают статус
     * "отсортировано" — иначе загрузка рейса заблокирована навсегда.
     */
    public void routeForFlight(Flight flight) {
        System.out.println("[Сортировка] Направление мест рейса " + flight.getNumber() + " к загрузке:");
        for (Baggage piece : flight.manifestSnapshot()) {
            BaggageStatus pieceStatus = piece.getStatus();
            if (pieceStatus.isProblem() || pieceStatus == BaggageStatus.IN_TRANSIT
                    || pieceStatus == BaggageStatus.ISSUED || pieceStatus == BaggageStatus.LOADED) {
                System.out.println("[Сортировка] Место багажа " + piece.getTagNumber() + " пропущено: статус \""
                        + pieceStatus.description() + "\"");
                continue;
            }

            if (!piece.isScreeningPassed()) {
                System.out.println("[Сортировка] Правило 5: место багажа " + piece.getTagNumber()
                        + " не прошло досмотр — к загрузке не направляется");
                continue;
            }

            if (piece instanceof Scannable) {
                String barcode = ((Scannable) piece).scanBarcode();
                piece.markStatus(BaggageStatus.SORTED);
                System.out.println("[Сортировка] Место багажа " + barcode + " направлено к загрузке, статус: отсортировано");
            } else {
                System.out.println("[Сортировка] Место багажа " + piece.getTagNumber()
                        + " не поддерживает Scannable: направляется на ручную обработку, сортируется вручную");
                piece.markStatus(BaggageStatus.SORTED);
            }
        }
    }

    /**
     * Читает манифест через пакетный метод Flight.manifestSnapshot():
     * в C++ для этого понадобился бы friend, в Java достаточно пакета.
     */
    public void printManifestSummary(Flight flight) {
        int total = 0;
        double weight = 0.0;
        for (Baggage piece : flight.manifestSnapshot()) {
            total++;
            weight += piece.getWeightKg();
        }
        System.out.println("[Сортировка] Сводка манифеста рейса " + flight.getNumber() + " (пакетный доступ): мест "
                + total + ", суммарный вес " + weight + " кг");
    }
}
