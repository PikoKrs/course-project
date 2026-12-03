package baggage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== ЛР6 ч.2. Статический полиморфизм: перегрузка, обобщения, record вместо операторов (Java) ===");
        System.out.println();

        try (BaggageLog log = new BaggageLog("S7-402")) {
            System.out.println("--- 1. Приёмка: успех и OverweightException (правило 4) ---");
            BaggageNorm norm = new BaggageNorm();
            List<Baggage> loadout = new ArrayList<>();
            loadout.add(new StandardBaggage("БАГ-240100", "13.11.2026", 18.0, 115.0));
            loadout.add(new OversizeBaggage("БАГ-240101", "13.11.2026", 22.0, 215.0, "велосипед", 180.0));
            loadout.add(new FragileBaggage("БАГ-240102", "13.11.2026", 12.0, 105.0));

            try {
                for (Baggage piece : loadout) {
                    piece.acceptAtCheckIn(norm);
                }
                log.log("Все три места приняты без нарушений");
            } catch (OverweightException e) {
                System.out.println("  Перехвачен OverweightException (вес " + e.getWeightKg() + " кг): " + e.getMessage());
            } catch (BaggageRuleException e) {
                System.out.println("  Перехвачен BaggageRuleException: " + e.getMessage());
            }

            try {
                System.out.println("  Попытка приёма места весом 35 кг:");
                StandardBaggage heavy = new StandardBaggage("БАГ-240103", "13.11.2026", 35.0, 135.0);
                heavy.acceptAtCheckIn(norm);
            } catch (OverweightException e) {
                System.out.println("  Перехвачен OverweightException (вес " + e.getWeightKg() + " кг): " + e.getMessage());
                log.log("Отказ: перевес 35 кг");
            } catch (BaggageRuleException e) {
                System.out.println("  Перехвачен BaggageRuleException: " + e.getMessage());
            }

            System.out.println();
            System.out.println("--- 2. Раннее и позднее связывание ---");
            System.out.println("final getTagNumber() — статическая (ранняя) привязка: " + loadout.get(0).getTagNumber());
            System.out.println("describe() с @Override — динамическая (поздняя) привязка: " + loadout.get(0).describe());

            System.out.println();
            System.out.println("--- 3. Рейс: успех и CheckinClosedException (правило 9) ---");
            Flight flight = new Flight("S7-402", "Барнаул", "Москва", 2, 80.0);
            StandardBaggage checked = new StandardBaggage(BaggageTag.generateNumber(), "13.11.2026", 19.5, 110.0);
            try {
                checked.acceptAtCheckIn(norm);
                flight.addBaggage(checked);
                log.log("Место назначено на рейс S7-402");

                flight.closeCheckIn();
                System.out.println("  Попытка добавить место после закрытия регистрации:");
                flight.addBaggage(checked);
            } catch (CheckinClosedException e) {
                System.out.println("  Перехвачен CheckinClosedException (рейс " + e.getFlightNumber() + "): " + e.getMessage());
            } catch (BaggageRuleException e) {
                System.out.println("  Перехвачен BaggageRuleException: " + e.getMessage());
            }

            System.out.println();
            System.out.println("--- 4. FlightCapacityException (правило 7) ---");
            Flight capacityProbe = new Flight("S7-999", "Барнаул", "Томск", 1, 80.0);
            try {
                capacityProbe.addBaggage(new StandardBaggage(BaggageTag.generateNumber(), "13.11.2026", 15.0, 100.0));
                System.out.println("  Попытка добавить второе место в отсек на 1 место:");
                capacityProbe.addBaggage(new StandardBaggage(BaggageTag.generateNumber(), "13.11.2026", 16.0, 100.0));
            } catch (FlightCapacityException e) {
                System.out.println("  Перехвачен FlightCapacityException (рейс " + e.getFlightNumber() + "): " + e.getMessage());
            } catch (BaggageRuleException e) {
                System.out.println("  Перехвачен BaggageRuleException: " + e.getMessage());
            }

            System.out.println();
            System.out.println("--- 5. NotOnRouteException (правило 8) ---");
            try {
                flight.assign(loadout.get(0), "S7-402 / S7-210");
                System.out.println("  Попытка назначить место на рейс вне маршрута билета:");
                Flight wrongFlight = new Flight("S7-777", "Новосибирск", "Сочи", 3, 90.0);
                wrongFlight.assign(loadout.get(0), "S7-402 / S7-210");
            } catch (NotOnRouteException e) {
                System.out.println("  Перехвачен NotOnRouteException (рейс " + e.getFlightNumber() + "): " + e.getMessage());
            } catch (BaggageRuleException e) {
                System.out.println("  Перехвачен BaggageRuleException: " + e.getMessage());
            }

            System.out.println();
            System.out.println("--- 6. NotClearedException (правила 5-6) и загрузка после досмотра ---");
            try {
                flight.loadManifest();
            } catch (NotClearedException e) {
                System.out.println("  Перехвачен NotClearedException (место " + e.getTagNumber() + "): " + e.getMessage());
                log.log("Отказ загрузки: место не прошло досмотр");
            }

            System.out.println("  Место багажа " + checked.getTagNumber() + " проходит досмотр и сортировку:");
            checked.markStatus(BaggageStatus.SCREENING);
            checked.markStatus(BaggageStatus.SORTED);
            try {
                flight.loadManifest();
            } catch (NotClearedException e) {
                System.out.println("  Перехвачен NotClearedException: " + e.getMessage());
            }

            System.out.println();
            System.out.println("--- 7. DuplicateTagException (правило 2) ---");
            try {
                System.out.println("  Попытка оформить бирку с уже выданным номером БАГ-240100:");
                BaggageTag duplicate = new BaggageTag("БАГ-240100", "13.11.2026");
            } catch (DuplicateTagException e) {
                System.out.println("  Перехвачен DuplicateTagException: " + e.getMessage());
            } catch (BaggageRuleException e) {
                System.out.println("  Перехвачен BaggageRuleException: " + e.getMessage());
            } finally {
                System.out.println("  finally: обработка секции повторной бирки завершена");
            }

            System.out.println();
            System.out.println("--- 8. Общий обработчик BaggageRuleException (правило 12) ---");
            try {
                loadout.get(1).markStatus(BaggageStatus.ACCEPTED);
            } catch (BaggageRuleException e) {
                System.out.println("  Частный тип не указан — сработал общий обработчик иерархии:");
                System.out.println("  Перехвачено BaggageRuleException: " + e.getMessage());
            }

            System.out.println();
            System.out.println("--- 9. Сортировка через интерфейс Scannable (instanceof) ---");
            SortingSystem sorting = new SortingSystem();
            sorting.routeBatchToLoading(loadout);
            System.out.println("FragileBaggage не реализует Scannable — instanceof не сработал, место ушло на ручную обработку");
            log.log("Сортировка партии завершена");

            System.out.println();
            System.out.println("--- 10. Динамическое конфигурирование политики сбора ---");
            CheckInDesk desk = new CheckInDesk("N1");
            StandardBaggage feeProbe = new StandardBaggage("БАГ-240104", "13.11.2026", 26.0, 120.0);
            feeProbe.acceptAtCheckIn(norm);
            desk.registerPiece(feeProbe);
            desk.setFeePolicy(new PromoFeePolicy());
            desk.registerPiece(feeProbe);
            desk.setFeePolicy(new OversizeFeePolicy());
            desk.registerPiece(feeProbe);

            System.out.println();
            System.out.println("--- 11. Стандартный интерфейс Comparable: манифест по весу ---");
            Flight sortableFlight = new Flight("S7-402", "Барнаул", "Москва", 5, 120.0);
            sortableFlight.addBaggage(new StandardBaggage(BaggageTag.generateNumber(), "13.11.2026", 23.5, 115.0));
            sortableFlight.addBaggage(new StandardBaggage(BaggageTag.generateNumber(), "13.11.2026", 12.0, 90.0));
            sortableFlight.addBaggage(new StandardBaggage(BaggageTag.generateNumber(), "13.11.2026", 18.0, 110.0));
            System.out.println("До сортировки:");
            sortableFlight.printManifest();
            sortableFlight.sortManifestByWeight();

            System.out.println();
            System.out.println("--- 12. record Rubles: plus/times/compareTo вместо операторов ---");
            Rubles perKgRate = Rubles.ofRubles(500);
            Rubles overweightFee = perKgRate.times(3);
            Rubles oversizeFee = Rubles.ofRubles(2500);
            Rubles totalFee = overweightFee.plus(oversizeFee);
            System.out.println("  Сбор за перевес 3 кг: " + overweightFee);
            System.out.println("  Сбор за негабарит: " + oversizeFee);
            totalFee = totalFee.plus(new Rubles(100, 0));
            System.out.println("  Итого со сбором за хранение: " + totalFee);
            System.out.println("  oversizeFee.compareTo(totalFee) < 0: " + (oversizeFee.compareTo(totalFee) < 0));
            System.out.println("  overweightFee.equals(new Rubles(1500, 0)): " + overweightFee.equals(new Rubles(1500, 0)));
            System.out.println("  Акция 3 кг по 250 руб.: " + Rubles.ofRubles(250).times(3));
            System.out.println("  record сам создаёт equals/hashCode/toString: new Rubles(10, 5) -> " + new Rubles(10, 5));

            System.out.println();
            System.out.println("--- 13. Перегрузка findBaggage и пакетный доступ (аналог friend) ---");
            Flight searchFlight = new Flight("S7-211", "Барнаул", "Москва", 3, 80.0);
            searchFlight.addBaggage(new StandardBaggage("БАГ-240130", "14.11.2026", 21.0, 120.0));
            searchFlight.addBaggage(new StandardBaggage("БАГ-240131", "14.11.2026", 26.0, 120.0));
            searchFlight.addBaggage(new StandardBaggage("БАГ-240132", "14.11.2026", 14.0, 120.0));

            Baggage byTag = searchFlight.findBaggage("БАГ-240131");
            System.out.println("  findBaggage(\"БАГ-240131\") — версия по номеру бирки: " + byTag);
            Baggage byWeight = searchFlight.findBaggage(25.0);
            System.out.println("  findBaggage(25.0) — версия по минимальному весу: " + byWeight);

            SortingSystem sorter = new SortingSystem();
            sorter.printManifestSummary(searchFlight);

            System.out.println();
            System.out.println("--- 14. Обобщённый метод percent с ограничением <T extends Number> ---");
            System.out.println("  Заполняемость отсека: " + BaggageMath.percent(60.0, 80.0) + " % (T = Double)");
            System.out.println("  Доля мест со сбором за перевес: " + BaggageMath.percent(1, 3)
                    + " % (T = Integer: int упакован)");

            System.out.println();
            System.out.println("--- 15. Обобщённый класс Batch<T extends Baggage> с обобщённым методом ---");
            Batch<Baggage> sortingBatch = new Batch<>("Сортировочная партия");
            Batch<StandardBaggage> checkinBatch = new Batch<>("Партия обычных мест");
            checkinBatch.add(new StandardBaggage("БАГ-240133", "14.11.2026", 18.0, 120.0));
            checkinBatch.add(new StandardBaggage("БАГ-240134", "14.11.2026", 27.0, 120.0));
            System.out.println("  Партия \"" + checkinBatch.getTitle() + "\": мест " + checkinBatch.size()
                    + ", со сбором за сверхнорматив: " + checkinBatch.countFeeCharged(norm));
            System.out.println("  checkinBatch.get(1) — StandardBaggage без приведения типа: бирка "
                    + checkinBatch.get(1).getTagNumber());
            sortingBatch.takeAll(checkinBatch); // U = StandardBaggage — наследник Baggage
            // Не компилируется: U = Baggage — не наследник StandardBaggage (ограничение U extends T):
            // checkinBatch.takeAll(sortingBatch);
            sortingBatch.add(new OversizeBaggage("БАГ-240135", "14.11.2026", 22.0, 215.0, "лыжи", 170.0));
            System.out.println("  В общей партии мест разных типов: " + sortingBatch.size()
                    + ", со сбором: " + sortingBatch.countFeeCharged(norm));
            for (int i = 0; i < sortingBatch.size(); i++) {
                System.out.println("    " + sortingBatch.get(i));
            }

            System.out.println();
            System.out.println("=== ЛР7 ч.2. Контейнеры, Stream API, sealed+record вместо variant, лямбды (секции 16-22) ===");

            System.out.println();
            System.out.println("--- 16. Коллекции: массив T[], ArrayList, LinkedList, TreeMap, subList ---");

            // Массив T[] фиксированной длины: ставка сбора за кг перевеса по классам обслуживания.
            Rubles[] excessRates = { Rubles.ofRubles(500), Rubles.ofRubles(250), Rubles.ofRubles(0) };
            System.out.println("  Ставка сбора за кг перевеса (массив T[]): эконом " + excessRates[0] + ", бизнес "
                    + excessRates[1] + ", первый класс " + excessRates[2]);

            // ArrayList — основной список, аналог std::vector: ссылки на объекты базового
            // и производного классов лежат в одной коллекции напрямую, без умных указателей.
            List<Baggage> fund = new ArrayList<>();
            fund.add(new StandardBaggage("БАГ-240170", "16.11.2026", 21.5, 117.0));
            fund.add(new OversizeBaggage("БАГ-240171", "16.11.2026", 24.0, 218.0, "велосипед", 180.0));
            fund.add(new StandardBaggage("БАГ-240172", "16.11.2026", 26.5, 125.0));
            fund.add(new FragileBaggage("БАГ-240173", "16.11.2026", 11.0, 106.0));
            fund.add(new StandardBaggage("БАГ-240174", "16.11.2026", 14.5, 112.0));

            // LinkedList — очередь на досмотр: вставка и удаление в середине не сдвигают остальные.
            LinkedList<String> screeningQueue = new LinkedList<>(List.of("БАГ-240160", "БАГ-240161", "БАГ-240162"));
            System.out.println("  Очередь на досмотр (LinkedList):" + BaggageMath.queueLine(screeningQueue));

            int queuePos = screeningQueue.indexOf("БАГ-240161"); // аналог std::find
            screeningQueue.add(queuePos, "БАГ-240163");          // вставка в середину очереди
            System.out.println("  БАГ-240163 вставлен перед БАГ-240161:" + BaggageMath.queueLine(screeningQueue));
            screeningQueue.remove("БАГ-240161");                 // аналог std::erase
            System.out.println("  БАГ-240161 прошёл досмотр и выбыл:" + BaggageMath.queueLine(screeningQueue));
            System.out.println("  Первые два места очереди (subList — представление без копии): "
                    + screeningQueue.subList(0, 2));

            // TreeMap — ведомость сборов «бирка -> сумма», обход по порядку ключей (аналог std::map).
            FeeLedger ledger = new FeeLedger(23.0);
            ledger.recordFee("БАГ-240161", Rubles.ofRubles(1500));
            ledger.recordFee("БАГ-240163", Rubles.ofRubles(2500));
            ledger.recordFee("БАГ-240160", Rubles.ofRubles(300));
            ledger.print();
            System.out.println("  Итого по ведомости: " + ledger.total());

            System.out.println();
            System.out.println("--- 17. Stream API: минимум/максимум, сортировка, поиск ---");

            // Collections.min/max с компаратором — аналог min_element/max_element с проекцией.
            Baggage lightest = Collections.min(fund, Comparator.comparingDouble(Baggage::getWeightKg));
            Baggage heaviest = Collections.max(fund, Comparator.comparingDouble(Baggage::getWeightKg));
            System.out.println("  Самое лёгкое место: " + lightest.getTagNumber() + " (" + lightest.getWeightKg()
                    + " кг), самое тяжёлое: " + heaviest.getTagNumber() + " (" + heaviest.getWeightKg() + " кг)");

            // sort по компаратору-лямбде (аналог std::ranges::sort с правилом сравнения).
            fund.sort(Comparator.comparingDouble(Baggage::getWeightKg));
            System.out.println("  Фонд после сортировки по весу:");
            fund.forEach(piece -> System.out.println("    " + piece.getTagNumber() + " — " + piece.getWeightKg()
                    + " кг"));

            // filter + findFirst: Optional — результата может не быть (аналог find_if с проверкой end()).
            Optional<Baggage> feePaying = fund.stream().filter(piece -> piece.excessFee(norm) > 0.0).findFirst();
            String feePayingText = feePaying
                    .map(piece -> piece.getTagNumber() + ", сбор " + Rubles.ofRubles((long) piece.excessFee(norm)))
                    .orElse("не найдено");
            System.out.println("  Первое место со сбором (findFirst): " + feePayingText);

            // anyMatch (аналог any_of): есть ли место тяжелее абсолютного предела 32 кг.
            boolean overLimit = fund.stream().anyMatch(piece -> piece.getWeightKg() > 32.0);
            System.out.println("  Есть ли место тяжелее 32 кг (anyMatch): " + overLimit);

            System.out.println();
            System.out.println("--- 18. Stream API: копирование, удаление, преобразование ---");

            // Копия целиком — конструктор (аналог std::ranges::copy + back_inserter).
            List<Baggage> archive = new ArrayList<>(fund);
            System.out.println("  Копия фонда целиком (new ArrayList<>(...)): " + archive.size() + " мест");

            // filter -> toList: подборка ссылок без копирования самих объектов.
            List<Baggage> oversizePickup = fund.stream().filter(piece -> piece instanceof OversizeBaggage).toList();
            System.out.println("  Подборка негабарита (filter -> toList): " + oversizePickup.size() + " мест");
            oversizePickup.forEach(piece -> System.out.println("    " + piece));

            // removeIf — удаление одним вызовом (аналог std::erase_if).
            int beforeErase = fund.size();
            fund.removeIf(piece -> piece instanceof FragileBaggage);
            System.out.println("  removeIf убрал хрупкие места: " + beforeErase + " -> " + fund.size());

            // map — преобразование каждого элемента (аналог transform), toList — материализация.
            List<Rubles> fundFees = fund.stream().map(piece -> Rubles.ofRubles((long) piece.excessFee(norm)))
                    .toList();
            System.out.println("  Сборы по фонду (map):" + BaggageMath.queueLine(fundFees));
            System.out.println("  Первые два сбора (subList): " + fundFees.subList(0, 2));

            System.out.println();
            System.out.println("--- 19. sealed interface + record + instanceof вместо std::variant/std::visit ---");

            List<FeePayment> payments = List.of(new Cash(Rubles.ofRubles(1500)),
                    new Card(Rubles.ofRubles(2500), "4421"), new Waiver("сотрудник авиакомпании"));
            payments.forEach(payment -> System.out.println("  " + FeePaymentOps.describe(payment)));

            Rubles received = payments.stream().map(FeePaymentOps::amount).reduce(Rubles.ofRubles(0), Rubles::plus);
            System.out.println("  В кассу поступило: " + received + " (списание кассу не пополняет)");

            if (payments.get(0) instanceof Cash cash) {
                System.out.println("  instanceof Cash: первая оплата наличными, сумма " + cash.amount());
            }
            System.out.println("  sealed перечисляет все варианты, но полноту instanceof-цепочки компилятор JDK 17"
                    + " не проверяет (паттерн switch — с Java 21)");

            System.out.println();
            System.out.println("--- 20. Захват: только «эффективно финальные» переменные ---");

            double limitKg = 23.0;
            Predicate<Baggage> heavierThanLimit = piece -> piece.getWeightKg() > limitKg; // захват limitKg
            long capturedCount = fund.stream().filter(heavierThanLimit).count();
            // limitKg = 20.0; // не скомпилируется: limitKg захвачен лямбдой, переменная обязана остаться final
            System.out.println("  Лямбда захватила limitKg = " + limitKg + " кг: мест тяжелее " + capturedCount);
            System.out.println("  Изменить limitKg после создания лямбды нельзя: присваивание не скомпилируется");

            // Поле объекта менять можно: лямбда в countOverweight захватывает this и видит новое значение.
            ledger.setAllowance(15.0);
            System.out.println("  FeeLedger: лимит поля изменён 23 -> 15 кг, мест тяжелее: "
                    + ledger.countOverweight(fund));

            System.out.println();
            System.out.println("--- 21. Поле-делегат BiFunction: правило сбора как лямбда ---");

            // Правило задаётся лямбдой прямо в конструкторе — без класса политики из ЛР5.
            FeeCalculator calculator = new FeeCalculator((piece, n) -> piece.getWeightKg() <= n.getMaxWeightKg()
                    ? Rubles.ofRubles(0)
                    : Rubles.ofRubles((long) ((piece.getWeightKg() - n.getMaxWeightKg()) * 500.0)));

            StandardBaggage ruleProbe = new StandardBaggage("БАГ-240180", "16.11.2026", 26.0, 120.0);
            System.out.println("  Базовое правило (500 руб. за кг перевеса): место 26 кг — сбор "
                    + calculator.feeFor(ruleProbe, norm));

            // Поведение заменяется другой лямбдой: акция 250 руб. за кг, но не больше 2000 руб.
            calculator.setRule((piece, n) -> {
                if (piece.getWeightKg() <= n.getMaxWeightKg()) {
                    return Rubles.ofRubles(0);
                }
                long fee = (long) ((piece.getWeightKg() - n.getMaxWeightKg()) * 250.0);
                return fee > 2000 ? Rubles.ofRubles(2000) : Rubles.ofRubles(fee);
            });
            System.out.println("  Акция (250 руб./кг, потолок 2000 руб.): место 26 кг — сбор "
                    + calculator.feeFor(ruleProbe, norm));

            StandardBaggage heavyRuleProbe = new StandardBaggage("БАГ-240181", "16.11.2026", 34.0, 130.0);
            System.out.println("  Акция: место 34 кг (перевес 11 кг, потолок сработал) — сбор "
                    + calculator.feeFor(heavyRuleProbe, norm));

            System.out.println();
            System.out.println("--- 22. Обобщённых лямбд нет: обобщённый метод вместо лямбды с auto ---");

            System.out.print("  Сборы фонда (List<Rubles>):");
            BaggageMath.printAll(fundFees);
            System.out.print("  Очередь досмотра (LinkedList<String>):");
            BaggageMath.printAll(screeningQueue);
            System.out.println("  Один метод printAll<T> обслуживает оба контейнера: у лямбды Java один");
            System.out.println("  конкретный тип параметра, обобщённый код пишется обобщённым методом");

            System.out.println();
            System.out.println("  Исключение внутри try-with-resources: журнал закроется при любом исходе");
            String broken = null;
            try (BaggageLog closingLog = new BaggageLog("S7-210")) {
                closingLog.log("Начата обработка рейса S7-210");
                broken.length();
            } catch (NullPointerException e) {
                System.out.println("  Перехвачен NullPointerException: ресурс журнала всё равно освобождён");
            }
        }

        System.out.println();
        System.out.println("=== Демонстрация завершена ===");
    }
}
