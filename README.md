# Курсовой проект «Проектирование автоматизированной системы контроля и обработки багажа авиапассажиров»

Выполнил: Кривов Д. Р., группа ПИ-53, вариант 98.
Языки проекта: **C++** и **Java**.

Проект развивается через лабораторные работы ЛР2–ЛР6: каждая работа — следующий
этап одного и того же приложения по описанию предметной области
(приём, досмотр, сортировка, загрузка и выдача багажа авиапассажиров).

## Курсовой проект — итоговое приложение (ветка `course-project-java`, Java)

Итоговая сборка курса: доработанное до полноценного приложения ядро из
лабораторных (`lab-07-java`) + комплект UML-диаграмм. Приложение
`baggage.BaggageApp` — консольное меню, покрывающее все 5 сценариев и все
14 правил описания предметной области (задание 2, вариант 98).

Доработка относительно ЛР5–ЛР7 (все нововведения — на Java):

| Что добавлено | Классы | Что демонстрирует |
|---|---|---|
| Пассажир и билет | `Passenger`, `Ticket`, `Route` | правило 1 (место принадлежит пассажиру), правило 8 (рейс в маршруте билета); композиции `Passenger→Ticket`, `Ticket→Route`, `Ticket→BaggageNorm`, агрегация `Route→Flight` |
| Полный приём по билету | `CheckInDesk.acceptPiece` | сценарий 1 целиком: сверка маршрута, норма тарифа, предельный вес, оплата сбора, отрывная часть бирки |
| Досмотр | `ScreeningPoint`, `ProhibitedItem` | сценарий 3 со всеми ветками: устранимый предмет, отказ пассажира, опасный груз, запрещённый к обороту (правила 5, 6, 12, 13, 14) |
| Полёт и выдача | `Flight.depart/arrive`, `DeliveryBelt` | правило 10: выдача только после сверки бирки с отрывной частью |
| Нештатные ситуации | `LossReport`, `BaggageOffice` | сценарии 4–5: акт о розыске, досыл ближайшим рейсом, выдача по акту, уведомления (правила 10, 11) |
| Переоформление | `CheckInDesk.rebookPiece` | UC-6: снятое место на другой рейс; отказ для изъятого (правило 14) |
| Меню приложения | `BaggageApp` | рабочий инструмент сотрудника: 11 операций, отчёты, журнал сеанса |

Покрытие правил предметной области:

| Правило | Где проверяется |
|---|---|
| 1. Билет действителен, место принадлежит пассажиру | `CheckInDesk.acceptPiece`, `Passenger.hasTicketFor` |
| 2. Ровно одна бирка, номера уникальны | `BaggageTag` (статический генератор, `issuedNumbers`) |
| 3. Норма тарифа без доплаты | `Baggage.excessFee`, норма из билета `Ticket.getNorm()` |
| 4. Предельный вес 32 кг | `CheckInDesk.acceptPiece` (отказ до расчёта сбора), `OverweightException` |
| 5. Досмотр до сортировки и загрузки | `ScreeningPoint.inspect`, `SortingSystem.routeForFlight`, `Flight.loadManifest` |
| 6. Запрещённый предмет блокирует загрузку | `ProhibitedItem`, `rebookPiece`, `resolveRemoved` |
| 7. Вместимость отсека | `Flight.addBaggage`, `FlightCapacityException` |
| 8. Рейс в маршруте билета | `Route.contains`, `NotOnRouteException` |
| 9. Закрытие регистрации | `Flight.isCheckInOpen/closeCheckIn`, `CheckinClosedException` |
| 10. Выдача после сверки бирок | `DeliveryBelt.issue`, `BaggageTag.verifyAgainstStub` |
| 11. Не более одного открытого акта | `BaggageOffice.openReport/closeReportsFor` |
| 12. Статусы только вперёд | `Baggage.markStatus`, `BaggageStatus` |
| 13. Снятие пассажира снимает его места | `Flight.removePassengerBaggage` |
| 14. Изъятое место не переоформляется | `Baggage.confiscate`, `rebookPiece` |

UML-диаграммы курсового проекта (`docs/diagrams/src/*.puml`, экспорт —
`docs/diagrams/export/*.png`; перегенерация PlantUML:
`java -jar plantuml.jar -charset UTF-8 -Playout=smetana -o ../export -tsvg docs/diagrams/src/*.puml`):

| Диаграмма | Файл | Содержание |
|---|---|---|
| вариантов использования | `use-case` | актёры и UC-1…UC-6 с включениями и расширениями (согласована с защитой задания 3) |
| классов | `class-model` | статическая модель приложения: композиции, агрегации, ассоциации, интерфейсы |
| последовательности | `sequence-checkin` | сценарий 1, шаги 1–4: приём места по билету с ветвлением сценария 2 |
| последовательности | `sequence-processing` | сценарий 1, шаги 5–8 и сценарий 3: досмотр (alt-ветки), сортировка, загрузка, выдача |
| последовательности | `sequence-delayed` | сценарий 4: задержка, акт о розыске, досыл, выдача по акту, закрытие акта |
| состояний | `state-baggage` | жизненный цикл места багажа, правило 12 |
| деятельности | `activity-screening` | сценарий 3: досмотр с ветвлениями по категориям предметов |

## Структура репозитория

```
cpp/    — реализация на C++ (классы предметной области)
java/   — реализация на Java (package baggage)
report/ — отчёты по работам (pdf)
```

## Сборка и запуск

### C++ (MSVC, x64 Native Tools Command Prompt)

    cl /nologo /EHsc /utf-8 /std:c++17 cpp\*.cpp /Fe:baggage.exe
    baggage.exe

Перед запуском переключите консоль в UTF-8, чтобы русский вывод читался:

    chcp 65001

### C++ (MinGW g++)

    g++ -std=c++17 -Wall cpp\*.cpp -o baggage
    ./baggage

### Java (JDK)

    javac -encoding UTF-8 -d out java/src/baggage/*.java
    java -Dfile.encoding=UTF-8 -cp out baggage.Main

### Быстрый запуск (Windows, без настройки кодировки)

    run-app.cmd   — интерактивное приложение курсового проекта (можно двойным кликом)
    run-labs.cmd  — демонстрация лабораторных (baggage.Main)

Батники сами включают UTF-8 в консоли (chcp 65001), при необходимости собирают
проект и запускают приложение. Вручную — в cmd перед запуском выполните
`chcp 65001` (кодировка консоли и вывода Java должны совпадать, иначе
появляются «крокозябры»); в PowerShell аргумент записывается в кавычках:
`java "-Dfile.encoding=UTF-8" -cp out baggage.BaggageApp`.

### Java — приложение курсового проекта (консольное меню)

    javac -encoding UTF-8 -d out java/src/baggage/*.java
    java -Dfile.encoding=UTF-8 -cp out baggage.BaggageApp

Интерактивное приложение: регистрация мест на рейс с оплатой сбора, досмотр,
сортировка, загрузка, полёт, выдача со сверкой отрывной части бирки, задержка
стыковочного багажа, утеря, повреждение и переоформление. Эталонный вывод
полного сеанса — `console_output_app.txt`, входной сценарий сеанса —
`app_session_input.txt` (запуск: `java ... baggage.BaggageApp < app_session_input.txt`).
Тот же сеанс в виде «терминала» для просмотра — `docs/demo-session.html`.

## ЛР2 — классы, агрегация и композиция (ветка lab-02)

Классы (папка `cpp/`):

| Класс | Файлы | Связь | Ответственность |
|---|---|---|---|
| `BaggageTag` | `baggage_tag.hpp/.cpp` | — | багажная бирка: уникальный номер, дата оформления, сверка с отрывной частью (правило 2: номер не пуст) |
| `BaggagePiece` | `baggage_piece.hpp/.cpp` | **композиция** с биркой (поле-объект, живёт и умирает с местом) | место багажа: вес, габариты, статус; приём на стойке (правило 4: не более 32 кг), смена статуса только вперёд (правило 12) |
| `Flight` | `flight.hpp/.cpp` | **агрегация** мест (манифест хранит указатели, местами не владеет) | рейс: номер, аэропорты, вместимость; назначение мест (правило 7: мест и суммарный вес не больше вместимости отсека), закрытие регистрации (правило 9) |

Демонстрация (`cpp/main.cpp`): приём мест на рейс S7-402 Барнаул -> Москва —
корректный приём и отказы по правилам 4, 7 (вес и число мест), 9, 12;
композиция во вложенном блоке (деструкторы места и бирки подряд), агрегация
(место переживает уничтоженный рейс), работа по ссылке и по указателю,
`new`/`delete`, динамический массив объектов и массив динамических объектов.

Эталонный вывод программы — `console_output.txt`.

## ЛР3 ч.1 — перенос на Java (ветка lab-03-java)

Классы (папка `java/src/baggage/`, package `baggage`, один класс — один файл):

| Класс | Файл | Связь | Ответственность |
|---|---|---|---|
| `BaggageTag` | `BaggageTag.java` | часть места (композиция: место создаёт бирку в своём конструкторе и наружу не отдаёт) | уникальный номер, дата оформления, сверка с отрывной частью (правила 2, 10) |
| `BaggageStatus` | `BaggageStatus.java` | — | enum статусов места багажа: описание и признак проблемного статуса (правило 12) |
| `BaggagePiece` | `BaggagePiece.java` | целое для бирки | вес, габариты, статус; приём (правило 4); состояние — переопределённый `toString()` |
| `Flight` | `Flight.java` | агрегация: `List<BaggagePiece>` из созданных снаружи мест | вместимость (правило 7), закрытие регистрации (правило 9) |
| `BaggageLog` | `BaggageLog.java` | — | журнал обработки, `AutoCloseable`: освобождение ресурса через try-with-resources |
| `Main` | `Main.java` | — | демонстрация: сценарий приёма, ссылки и копии, сборщик мусора (WeakReference + System.gc()) |

Эталонный вывод Java-программы — `console_output_java.txt`.

## ЛР4 ч.2 — наследование на Java (ветка lab-04-java)

Иерархия (`java/src/baggage/`): `abstract Baggage` → `StandardBaggage`,
`OversizeBaggage`, `final FragileBaggage`; `BaggageNorm`, `EquipmentSpec`.

| Элемент | Где | Как демонстрируется |
|---|---|---|
| abstract + protected | `Baggage`: `protected final BaggageTag tag`, поля веса/статуса | наследники используют в `excessFee`/`describe` |
| `super(...)` | конструкторы наследников | вызов конструктора базы, порядок виден по выводу |
| переопределение | `StandardBaggage.describe()` через `super.describe()`; `OversizeBaggage`/`FragileBaggage` — без | дополнение vs замена |
| final | `final class FragileBaggage` | запрет наследования |
| поверхностная копия | `StandardBaggage(StandardBaggage other)` | копия делит бирку: номера совпадают, правило 2 нарушено |
| глубокая копия | `OversizeBaggage(OversizeBaggage other)` | новая бирка (генератор) и новая спецификация |
| this | `equals`, конструктор копирования | сравнение ссылок, обращение к своим полям |
| статическое поле и метод | `BaggageTag.nextNumber`, `generateNumber()` | генератор уникальных номеров бирок |
| equals/hashCode | `Baggage` | места равны, если совпадает номер бирки |
| демонстрация | `Main.java` | список `Baggage` из наследников, полиморфные сборы |

Эталонный вывод Java-программы — `console_output_java.txt`.

## ЛР5 ч.2 — полиморфизм Java (ветка lab-05-java)

| Элемент | Где | Как демонстрируется |
|---|---|---|
| интерфейсы | `Scannable` (scanBarcode), `FeePolicy` (feeFor, name) | без префикса I — соглашение Java |
| множественное наследование | `OversizeBaggage extends Baggage implements Scannable` | класс + интерфейс |
| работа через интерфейс | `SortingSystem` | `instanceof Scannable`; `FragileBaggage` — на ручную обработку |
| раннее/позднее связывание | секции 9 вывода | `final getTagNumber()` — ранняя привязка; `describe()` с `@Override` — поздняя |
| динамическое конфигурирование | `CheckInDesk` + `FeePolicy` | `setFeePolicy()`: 1500 → 750 → 2500 руб. |
| стандартный интерфейс | `Baggage implements Comparable<Baggage>` | `Collections.sort` — манифест по весу |
| исключения | `BaggageRuleException extends RuntimeException` + `OverweightException`, `CheckinClosedException`, `FlightCapacityException`, `NotClearedException`, `NotOnRouteException`, `DuplicateTagException` | проверки правил бросают |
| try/catch/finally | `Main.java` | от частного к общему; `finally`; try-with-resources с `BaggageLog` — close() при любом исходе |

Сборка: `javac -encoding UTF-8 -d out java/src/baggage/*.java`, запуск: `java -Dfile.encoding=UTF-8 -cp out baggage.Main`.
Эталонный вывод - `console_output_java.txt`.

## ЛР6 ч.2 — статический полиморфизм Java (ветка lab-06-java)

| Элемент | Где | Как демонстрируется |
|---|---|---|
| перегрузка методов | `Flight.findBaggage` | две версии: по номеру бирки (`String`) и по минимальному весу (`double`) (секция 13) |
| перегруженный конструктор | `Rubles(long, int)` | вызывает канонический конструктор record через `this(...)` |
| вместо перегрузки операторов | `Rubles` (record) | `plus()`/`times()`/`compareTo()` — деньги в копейках; record сам создаёт equals/hashCode/toString (секция 12) |
| аналог friend | `Flight.manifestSnapshot()` | метод без модификатора — пакетный доступ; `SortingSystem.printManifestSummary()` читает манифест другого класса (секция 13) |
| обобщённый метод | `BaggageMath.percent` | `<T extends Number>`: `percent(60.0, 80.0)` и `percent(1, 3)` — int упакован в Integer (секция 14) |
| обобщённый класс | `Batch<T extends Baggage>` | партия мест багажа; обобщённый метод `takeAll(Batch<U>)` с ограничением `U extends T` |
| два типа-аргумента | секция 15 | `Batch<Baggage>` и `Batch<StandardBaggage>`; перенос партии обычных мест в общую |
| ограничение при компиляции | закомментированный вызов в `Main` | `checkinBatch.takeAll(sortingBatch)` — сообщение javac в отчёте |

Стирание типов: в отличие от шаблона C++, `Batch<StandardBaggage>` и `Batch<Baggage>`
во время работы — один и тот же класс; проверка тела — один раз по ограничению.

## ЛР7 ч.2 — коллекции, Stream API и лямбды Java (ветка lab-07-java)

| Элемент ч. 1 (C++) | Аналог Java | Где и как демонстрируется |
|---|---|---|
| `std::array` | массив `T[]` | `excessRates` — ставки сбора за кг перевеса по классам обслуживания (секция 16) |
| `std::vector<unique_ptr<Base>>` | `ArrayList<Baggage>` | фонд мест: базовый и все производные классы в одной коллекции — Java хранит ссылки, умные указатели не нужны (секция 16) |
| `std::list` | `LinkedList` | очередь на досмотр: `indexOf` + `add(pos, ...)` — вставка в середину, `remove` — выход из середины (секция 16) |
| `std::map` | `TreeMap` | `FeeLedger` — ведомость «бирка -> сумма», обход по порядку ключей; `merge(..., Rubles::plus)` вместо `operator[]` с `+=` |
| `std::span` | `List.subList` | первые два места очереди и первые два сбора — представление части списка без копии (секции 16, 18); прямого аналога `span` в Java нет |
| `min_element`/`max_element` | `Collections.min/max` | самое лёгкое и самое тяжёлое место, `Comparator.comparingDouble` — какое поле сравнивать (секция 17) |
| `find`, `find_if` | `indexOf`; `stream().filter(...).findFirst()` | бирка в очереди; первое место со сбором — `Optional` вместо проверки на `end()` (секция 17) |
| `copy`, `copy_if` | `new ArrayList<>(...)`; `stream().filter(...).toList()` | копия фонда целиком; подборка негабарита ссылками (секция 18) |
| `remove`, `remove_if` | `remove`; `removeIf` | выход бирки из очереди; хрупкие места убраны из фонда одним вызовом (секции 16, 18) |
| `sort` | `list.sort(Comparator)` | фонд по весу по компаратору-лямбде (секция 17) |
| `views::filter` | `stream().filter` | ленивая цепочка: вычисление при `findFirst()`/`toList()` (секции 17, 18) |
| `transform`, `views::transform` | `stream().map` | сбор по каждому месту фонда в `List<Rubles>` (секция 18) |
| `any_of` | `stream().anyMatch` | есть ли место тяжелее 32 кг (секция 17) |
| `std::variant` + `std::visit` | `sealed interface` + `record` + `instanceof` | `FeePayment permits Cash, Card, Waiver` — record-варианты оплаты; обработка цепочкой `instanceof` в `FeePaymentOps` (секция 19); паттерн `switch` — только с Java 21 |
| лямбда в алгоритме | лямбда-выражение | условия фильтрации, компараторы, `map` — везде лямбды; `Rubles::plus` — ссылка на метод |
| захват переменной | «эффективно финальные» | лямбда захватила `limitKg` — присваивание после создания не компилируется (закомментировано в секции 20); поле объекта менять можно: `FeeLedger.setAllowance`, лямбда видит новое значение |
| `std::function` в поле | поле `BiFunction<Baggage, BaggageNorm, Rubles>` | `FeeCalculator` — правило сбора задаётся лямбдой в конструкторе и меняется `setRule` (секция 21) |
| обобщённая лямбда | обобщённый метод | обобщённых лямбд в Java нет: `BaggageMath.printAll<T>` обслуживает `List<Rubles>` и `LinkedList<String>` (секция 22) |

Сборка: `javac -encoding UTF-8 -d out java/src/baggage/*.java`, запуск:
`java -Dfile.encoding=UTF-8 -cp out baggage.Main`.
Эталонный вывод - `console_output_java.txt`.

## Предметная область

Полное описание — в отчёте по заданию 2: глоссарий, сущности и связи,
5 сценариев обработки багажа, 14 правил и ограничений, статусы места багажа.
