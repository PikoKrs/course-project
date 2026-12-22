package baggage;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Курсовой проект: автоматизированная система контроля и обработки багажа
 * авиапассажиров. Консольное приложение с меню.
 *
 * Покрывает сценарии 1-5 и правила 1-14 описания предметной области
 * (задание 2, вариант 98): приём багажа по билету с оплатой сбора, досмотр с
 * обработкой запрещённых предметов, сортировка, загрузка, полёт, выдача со
 * сверкой отрывной части бирки, задержка стыковочного багажа, утеря,
 * повреждение и переоформление.
 *
 * Демонстрация приёмов ООП из лабораторных осталась в baggage.Main.
 */
public class BaggageApp {
    private final List<Flight> flights = new ArrayList<>();
    private final List<Passenger> passengers = new ArrayList<>();
    private final List<Baggage> pieces = new ArrayList<>();
    private final FeeLedger ledger = new FeeLedger(23.0);
    private final CheckInDesk desk = new CheckInDesk("N1", ledger);
    private final ScreeningPoint screening = new ScreeningPoint("Пункт досмотра D1");
    private final SortingSystem sorting = new SortingSystem();
    private final BaggageOffice office = new BaggageOffice();
    private final DeliveryBelt belt = new DeliveryBelt("Лента выдачи L1", office);
    private final Scanner input = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("=== АС контроля и обработки багажа авиапассажиров ===");
        System.out.println("Курсовой проект. Кривов Д. Р., ПИ-53, вариант 98");
        System.out.println();
        new BaggageApp().run();
    }

    private void run() {
        seedData();
        try (BaggageLog log = new BaggageLog("Курс")) {
            boolean working = true;
            while (working) {
                printMenu();
                int command = readInt("Команда: ", 0, 11);
                System.out.println();
                try {
                    switch (command) {
                        case 1:
                            registerPiece();
                            break;
                        case 2:
                            screenPiece();
                            break;
                        case 3:
                            sorting.routeForFlight(chooseFlight("Рейс: "));
                            break;
                        case 4:
                            chooseFlight("Рейс: ").loadManifest();
                            break;
                        case 5:
                            chooseFlight("Рейс: ").depart();
                            break;
                        case 6:
                            arriveAndIssue();
                            break;
                        case 7:
                            delayTransfer();
                            break;
                        case 8:
                            declareLost();
                            break;
                        case 9:
                            rebookPiece();
                            break;
                        case 10:
                            closeReport();
                            break;
                        case 11:
                            printReports();
                            break;
                        default:
                            working = false;
                            break;
                    }
                    if (working) {
                        log.log("выполнена команда " + command);
                    }
                } catch (BaggageRuleException e) {
                    System.out.println("  Отказ: " + e.getMessage());
                }
            }
        }
        System.out.println();
        System.out.println("=== Приложение завершено, ресурс журнала освобождён ===");
    }

    // ------------------------------------------------------------------
    // Данные системы
    // ------------------------------------------------------------------

    /** Стартовые данные: рейсы и пассажиры с билетами (маршрут + норма тарифа). */
    private void seedData() {
        Flight s7402 = new Flight("S7-402", "Барнаул", "Москва", 3, 100.0);
        Flight s7401 = new Flight("S7-401", "Барнаул", "Новосибирск", 3, 100.0);
        Flight s7210 = new Flight("S7-210", "Новосибирск", "Москва", 2, 90.0);
        Flight s7205 = new Flight("S7-205", "Новосибирск", "Москва", 3, 90.0);
        Flight s7214 = new Flight("S7-214", "Барнаул", "Новосибирск", 2, 80.0);
        Flight s7215 = new Flight("S7-215", "Новосибирск", "Москва", 3, 90.0);
        flights.add(s7402);
        flights.add(s7401);
        flights.add(s7210);
        flights.add(s7205);
        flights.add(s7214);
        flights.add(s7215);

        passengers.add(new Passenger("Кривов Дмитрий", "0405 123456", "ТК-100461",
                List.of(s7402), 23.0, 158.0));
        passengers.add(new Passenger("Иванов Иван", "0405 223344", "ТК-100462",
                List.of(s7401, s7210), 23.0, 158.0));
        passengers.add(new Passenger("Петрова Анна", "0405 990011", "ТК-100463",
                List.of(s7402), 23.0, 158.0));
        passengers.add(new Passenger("Сидоров Пётр", "0405 556677", "ТК-100464",
                List.of(s7214, s7215), 23.0, 158.0));

        System.out.println();
        System.out.println("Данные загружены: рейсов " + flights.size() + ", пассажиров " + passengers.size());
        for (Flight flight : flights) {
            System.out.println("  " + flight);
        }
        for (Passenger passenger : passengers) {
            System.out.println("  " + passenger);
        }
    }

    // ------------------------------------------------------------------
    // UC-1: приём места багажа на рейс (сценарии 1-2)
    // ------------------------------------------------------------------

    private void registerPiece() {
        Flight flight = chooseFlight("Рейс: ");
        Passenger passenger = choosePassenger("Пассажир: ");

        if (!passenger.hasTicketFor(flight)) {
            throw new NotOnRouteException(flight.getNumber(), passenger.getTicket().getRoute().toString());
        }

        boolean addMore = true;
        while (addMore) {
            int kind = readInt("Тип места (1 - обычное, 2 - негабарит, 3 - хрупкое): ", 1, 3);
            double weight = readDouble("Вес места, кг: ", 0.1, 60.0);

            // Правило 4: предельный вес 32 кг не преодолевается доплатой.
            BaggageNorm ticketNorm = passenger.getTicket().getNorm();
            if (weight > ticketNorm.getAbsoluteMaxWeightKg()) {
                throw new OverweightException(weight);
            }

            double dims = readDouble("Сумма трёх габаритов, см: ", 10.0, 400.0);
            Baggage piece = createPiece(kind, weight, dims);

            FeePayment payment = null;
            double fee = piece.excessFee(passenger.getTicket().getNorm());
            if (fee > 0.0) {
                System.out.println("Превышена норма провоза билета: сбор " + fee + " руб. (сценарий 2)");
                int payKind = readInt("Оплата (1 - наличные, 2 - карта, 3 - списание, 0 - отказ от оплаты): ", 0, 3);
                payment = payKind == 0 ? null : readPayment(payKind, fee);
            }

            desk.acceptPiece(passenger, piece, flight, payment);
            if (piece.getStatus() == BaggageStatus.ACCEPTED) {
                pieces.add(piece);
                addMore = readYesNo("Оформить ещё одно место этому пассажиру?");
            } else {
                addMore = false;
            }
        }
    }

    private Baggage createPiece(int kind, double weight, double dims) {
        String issueDate = "19.12.2026";
        switch (kind) {
            case 2:
                String itemName = readLine("Предмет (например, велосипед): ");
                double itemLength = readDouble("Длина предмета, см: ", 50.0, 350.0);
                return new OversizeBaggage(BaggageTag.generateNumber(), issueDate, weight, dims, itemName, itemLength);
            case 3:
                return new FragileBaggage(BaggageTag.generateNumber(), issueDate, weight, dims);
            default:
                return new StandardBaggage(BaggageTag.generateNumber(), issueDate, weight, dims);
        }
    }

    private FeePayment readPayment(int payKind, double fee) {
        Rubles amount = Rubles.ofRubles((long) fee);
        switch (payKind) {
            case 1:
                return new Cash(amount);
            case 2:
                String digits = readLine("Последние 4 цифры карты: ");
                return new Card(amount, digits);
            default:
                return new Waiver("сотрудник авиакомпании");
        }
    }

    // ------------------------------------------------------------------
    // UC-2: досмотр места багажа (сценарий 3)
    // ------------------------------------------------------------------

    private void screenPiece() {
        List<Baggage> pending = new ArrayList<>();
        for (Baggage piece : pieces) {
            if (piece.getStatus() == BaggageStatus.ACCEPTED) {
                pending.add(piece);
            }
        }
        if (pending.isEmpty()) {
            System.out.println("Нет мест, ожидающих досмотра");
            return;
        }

        System.out.println("Места, ожидающие досмотра:");
        for (int i = 0; i < pending.size(); i++) {
            Baggage piece = pending.get(i);
            System.out.println("  " + (i + 1) + " - " + piece.getTagNumber() + " (" + piece.getWeightKg() + " кг, владелец: "
                    + piece.getOwner().getName() + ")");
        }
        Baggage piece = pending.get(readInt("Место: ", 1, pending.size()) - 1);

        System.out.println("Результат проверки содержимого:");
        System.out.println("  0 - запрещённых предметов нет");
        System.out.println("  1 - powerbank (предмет устранимый)");
        System.out.println("  2 - газовый баллон (опасный груз)");
        System.out.println("  3 - огнестрельное оружие (запрещён к обороту)");
        System.out.println("  4 - наркотические вещества (запрещён к обороту)");
        int finding = readInt("Находка: ", 0, 4);
        ProhibitedItem found = finding == 0 ? null : ProhibitedItem.values()[finding - 1];

        Flight flight = flightOf(piece);
        screening.inspect(piece, found);

        if (found == null) {
            return;
        }

        if (found.getResolution() == ProhibitedItem.Resolution.REMOVABLE) {
            if (readYesNo("Пассажир убирает предмет из места багажа?")) {
                screening.resolveRemoved(piece);
            } else {
                screening.resolveRefused(piece, flight);
            }
        } else if (found.getResolution() == ProhibitedItem.Resolution.DANGEROUS) {
            screening.confiscateDangerous(piece, flight);
        } else {
            screening.confiscateContraband(piece, flight);
        }
    }

    /** Рейс, в манифесте которого состоит место (приоритет — рейс с открытой регистрацией). */
    private Flight flightOf(Baggage piece) {
        Flight found = null;
        for (Flight flight : flights) {
            if (flight.findBaggage(piece.getTagNumber()) != null) {
                if (flight.isCheckInOpen()) {
                    return flight;
                }
                if (found == null) {
                    found = flight;
                }
            }
        }

        if (found == null) {
            throw new BaggageRuleException("место багажа " + piece.getTagNumber() + " не назначено ни на один рейс");
        }
        return found;
    }

    // ------------------------------------------------------------------
    // UC-4: прилёт и выдача багажа (сценарии 1 и 5)
    // ------------------------------------------------------------------

    private void arriveAndIssue() {
        Flight flight = chooseFlight("Рейс: ");
        flight.arrive();
        belt.printReadyPieces(flight);

        if (!readYesNo("Выдавать место с ленты?")) {
            return;
        }

        String tagNumber = readLine("Номер бирки места: ");
        String stubNumber = readLine("Номер отрывной части, предъявленной пассажиром: ");
        Baggage issued = belt.issue(flight, tagNumber, stubNumber);

        // Сценарий 5: осмотр до выхода из зала прилёта.
        if (issued != null && readYesNo("Пассажир обнаружил повреждение места при осмотре?")) {
            office.openReport(issued, LossReport.Kind.DAMAGE, "повреждение корпуса, заявлено при осмотре в зале прилёта");
            issued.markDamaged();
            System.out.println("[Лента] По акту принимается решение о ремонте или о возмещении стоимости;"
                    + " денежные расчёты в границы модели не входят (задание 2, раздел 6)");
        }
    }

    // ------------------------------------------------------------------
    // Сценарий 4: задержка стыковочного багажа, акт и досыл
    // ------------------------------------------------------------------

    private void delayTransfer() {
        Flight transfer = chooseFlight("Стыковочный рейс (уходит без места): ");
        if (transfer.isCheckInOpen()) {
            transfer.closeCheckIn();
        }

        List<Baggage> candidates = new ArrayList<>();
        for (Baggage piece : pieces) {
            if (piece.getStatus() == BaggageStatus.IN_TRANSIT) {
                candidates.add(piece);
            }
        }
        if (candidates.isEmpty()) {
            System.out.println("Нет мест в пути: задерживать нечего");
            return;
        }

        System.out.println("Места в пути:");
        for (int i = 0; i < candidates.size(); i++) {
            Baggage piece = candidates.get(i);
            System.out.println("  " + (i + 1) + " - " + piece.getTagNumber() + " (владелец: "
                    + piece.getOwner().getName() + ", маршрут: " + piece.getOwner().getTicket().getRoute() + ")");
        }
        Baggage piece = candidates.get(readInt("Место, не успевшее на перегрузку: ", 1, candidates.size()) - 1);

        piece.markStatus(BaggageStatus.DELAYED);
        System.out.println("[Сортировка] Место багажа " + piece.getTagNumber() + " не поступило на загрузку рейса "
                + transfer.getNumber() + ": стыковочное время нарушено, статус: задержано (сценарий 4)");
        office.openReport(piece, LossReport.Kind.DELAY, "место не успело на стыковочный рейс " + transfer.getNumber());

        if (readYesNo("Отправить задержанное место ближайшим рейсом?")) {
            Flight courier = chooseFlight("Рейс досыла: ");
            office.dispatchDelayed(piece, courier);
        }
    }

    // ------------------------------------------------------------------
    // Утеря места багажа (акт о розыске)
    // ------------------------------------------------------------------

    private void declareLost() {
        List<Baggage> candidates = new ArrayList<>();
        for (Baggage piece : pieces) {
            if (piece.getStatus() == BaggageStatus.IN_TRANSIT) {
                candidates.add(piece);
            }
        }
        if (candidates.isEmpty()) {
            System.out.println("Нет мест в пути: объявлять утерянными нечего");
            return;
        }

        System.out.println("Места в пути:");
        for (int i = 0; i < candidates.size(); i++) {
            Baggage piece = candidates.get(i);
            System.out.println("  " + (i + 1) + " - " + piece.getTagNumber() + " (владелец: "
                    + piece.getOwner().getName() + ")");
        }
        Baggage piece = candidates.get(readInt("Место, не прибывшее в аэропорт назначения: ", 1, candidates.size()) - 1);

        piece.markStatus(BaggageStatus.LOST);
        office.openReport(piece, LossReport.Kind.LOST, "место не прибыло в аэропорт назначения");
        System.out.println("[Розыск] Организован розыск места багажа " + piece.getTagNumber()
                + "; обязательство перевозчика зафиксировано (денежные расчёты вне модели)");
    }

    // ------------------------------------------------------------------
    // UC-6: переоформление места на другой рейс
    // ------------------------------------------------------------------

    private void rebookPiece() {
        List<Baggage> candidates = new ArrayList<>();
        for (Baggage piece : pieces) {
            if (piece.getStatus() == BaggageStatus.REMOVED) {
                candidates.add(piece);
            }
        }
        if (candidates.isEmpty()) {
            System.out.println("Нет мест в статусе \"снято с рейса\"");
            return;
        }

        System.out.println("Места, снятые с рейсов:");
        for (int i = 0; i < candidates.size(); i++) {
            Baggage piece = candidates.get(i);
            System.out.println("  " + (i + 1) + " - " + piece.getTagNumber() + " (владелец: "
                    + piece.getOwner().getName() + (piece.isConfiscated() ? ", ИЗЪЯТО" : "")
                    + (piece.hasProhibitedItem() ? ", предмет не устранён" : "") + ")");
        }
        Baggage piece = candidates.get(readInt("Место: ", 1, candidates.size()) - 1);

        // Сценарий 3, шаг 5б: место переоформляется после устранения нарушения.
        // Для изъятого места (правило 14) вопрос об устранении не задаётся —
        // попытка переоформления завершится отказом.
        if (piece.hasProhibitedItem() && !piece.isConfiscated()) {
            if (!readYesNo("Пассажир убрал запрещённый предмет из места багажа?")) {
                System.out.println("[Стойка] Предмет не устранён: переоформление невозможно (правило 6)");
                return;
            }
            piece.clearProhibitedItem();
            System.out.println("[Стойка] Предмет удалён из места багажа " + piece.getTagNumber()
                    + ", место передано на переоформление (сценарий 3, шаг 5б)");
        }

        Flight target = chooseFlight("Новый рейс: ");
        desk.rebookPiece(piece, target);
    }

    // ------------------------------------------------------------------
    // Акты и отчёты
    // ------------------------------------------------------------------

    private void closeReport() {
        office.printAll();
        if (office.isEmpty()) {
            return;
        }

        int choice = readInt("Номер акта в списке: ", 1, office.getReports().size());
        LossReport report = office.getReports().get(choice - 1);
        if (!report.isOpen()) {
            return;
        }

        String resolution = readLine("Решение по акту: ");
        report.close(resolution);
    }

    private void printReports() {
        System.out.println("Отчёты:");
        System.out.println("  1 - манифест рейса");
        System.out.println("  2 - ведомость сборов за сверхнорматив");
        System.out.println("  3 - акты о розыске");
        System.out.println("  4 - все места багажа со статусами");
        System.out.println("  5 - отрывные части бирок у пассажиров");
        int kind = readInt("Отчёт: ", 1, 5);
        System.out.println();

        switch (kind) {
            case 1:
                chooseFlight("Рейс: ").printManifest();
                break;
            case 2:
                ledger.print();
                System.out.println("  Итого по ведомости: " + ledger.total());
                break;
            case 3:
                office.printAll();
                break;
            case 4:
                System.out.println("Все места багажа в системе: " + pieces.size());
                for (Baggage piece : pieces) {
                    String marks = "";
                    if (piece.isDamaged()) {
                        marks += " [повреждено]";
                    }
                    if (piece.isConfiscated()) {
                        marks += " [изъято]";
                    }
                    if (piece.hasProhibitedItem()) {
                        marks += " [запрещённый предмет: " + piece.getProhibitedItem().label() + "]";
                    }
                    System.out.println("  " + piece + marks);
                }
                break;
            default:
                System.out.println("Отрывные части бирок у пассажиров (правило 10):");
                for (Passenger passenger : passengers) {
                    System.out.println("  " + passenger.getName() + ": " + passenger.stubSnapshot());
                }
                break;
        }
    }

    // ------------------------------------------------------------------
    // Меню и ввод
    // ------------------------------------------------------------------

    private void printMenu() {
        System.out.println();
        System.out.println("=== Главное меню ===");
        System.out.println(" 1 - Зарегистрировать место багажа на рейс (сценарии 1-2)");
        System.out.println(" 2 - Провести досмотр места багажа (сценарий 3)");
        System.out.println(" 3 - Сортировать места рейса");
        System.out.println(" 4 - Загрузить рейс");
        System.out.println(" 5 - Вылет рейса");
        System.out.println(" 6 - Прилёт рейса и выдача багажа (сценарии 1, 5)");
        System.out.println(" 7 - Задержка стыковочного багажа и досыл (сценарий 4)");
        System.out.println(" 8 - Объявить место утерянным");
        System.out.println(" 9 - Переоформить снятое место на другой рейс");
        System.out.println("10 - Закрыть акт о розыске");
        System.out.println("11 - Отчёты");
        System.out.println(" 0 - Выход");
    }

    private Flight chooseFlight(String prompt) {
        System.out.println("Рейсы:");
        for (int i = 0; i < flights.size(); i++) {
            Flight flight = flights.get(i);
            System.out.println("  " + (i + 1) + " - " + flight.getNumber() + " " + flight.getFromAirport() + " -> "
                    + flight.getToAirport() + (flight.isCheckInOpen() ? " (регистрация открыта)" : " (регистрация закрыта)"));
        }
        return flights.get(readInt(prompt, 1, flights.size()) - 1);
    }

    private Passenger choosePassenger(String prompt) {
        System.out.println("Пассажиры:");
        for (int i = 0; i < passengers.size(); i++) {
            System.out.println("  " + (i + 1) + " - " + passengers.get(i));
        }
        return passengers.get(readInt(prompt, 1, passengers.size()) - 1);
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = input.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // не число — повторный запрос ниже
            }
            System.out.println("  Введите число от " + min + " до " + max);
        }
    }

    private double readDouble(String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt);
            String line = input.nextLine().trim().replace(',', '.');
            try {
                double value = Double.parseDouble(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // не число — повторный запрос ниже
            }
            System.out.println("  Введите число от " + min + " до " + max);
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return input.nextLine().trim();
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String line = readLine(prompt + " (да/нет): ");
            if (line.equalsIgnoreCase("да") || line.equalsIgnoreCase("y") || line.equals("1")) {
                return true;
            }
            if (line.equalsIgnoreCase("нет") || line.equalsIgnoreCase("n") || line.equals("0")) {
                return false;
            }
            System.out.println("  Ответьте \"да\", \"нет\", 1 или 0");
        }
    }
}
