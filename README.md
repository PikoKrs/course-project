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

Начиная с ЛР6 — стандарт C++20 (оператор `<=>`, концепты):

    cl /nologo /EHsc /utf-8 /std:c++20 cpp\*.cpp /Fe:baggage.exe
    baggage.exe

Перед запуском переключите консоль в UTF-8, чтобы русский вывод читался:

    chcp 65001

### C++ (MinGW g++)

    g++ -std=c++20 -Wall cpp\*.cpp -o baggage
    ./baggage

### Java (JDK)

    javac -d out java/src/baggage/*.java
    java -cp out baggage.Main

### Java — приложение курсового проекта (консольное меню)

    javac -encoding UTF-8 -d out java/src/baggage/*.java
    java -Dfile.encoding=UTF-8 -cp out baggage.BaggageApp

Интерактивное приложение: регистрация мест на рейс с оплатой сбора, досмотр,
сортировка, загрузка, полёт, выдача со сверкой отрывной части бирки, задержка
стыковочного багажа, утеря, повреждение и переоформление. Эталонный вывод
полного сеанса — `console_output_app.txt`, входной сценарий сеанса —
`app_session_input.txt` (запуск: `java ... baggage.BaggageApp < app_session_input.txt`).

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

## ЛР3 ч.2 — умные указатели C++ (ветка lab-03-cpp)

Начиная с этой работы в C++-проекте используются только умные указатели;
`new`/`delete` в коде нет.

| Где | Владение | Почему |
|---|---|---|
| места багажа в `main` | `std::shared_ptr<BaggagePiece>` (`make_shared`) | единый владелец — стойка/пассажир; при выдаче место передаётся по общему владению |
| манифест рейса (`Flight`) | `std::vector<std::weak_ptr<BaggagePiece>>` | агрегация: рейс местами не владеет, перед использованием — `lock()` с проверкой |
| короткоживущие места | `std::unique_ptr<BaggagePiece>` (`make_unique`) | владелец один; уничтожение при выходе из блока; передача владения через `std::move` |
| массивы | `std::vector<BaggagePiece>` и `std::vector<std::unique_ptr<BaggagePiece>>` | вместо `new[]`/`delete[]` |
| бирка в месте | поле-объект по значению (не менялось с ЛР2) | композиция — самый надёжный вид владения |

Демонстрация (`cpp/main.cpp`): те же проверки правил, что и в ЛР2, плюс
`use_count()` при копировании/уничтожении `shared_ptr`, `std::move` с пустым
исходным указателем, `lock()` по живому и уничтоженному месту.

Эталонный вывод C++-программы — `console_output.txt`.

## ЛР4 — наследование C++ (ветка lab-04-cpp)

Иерархия (папка `cpp/`): `BaseBaggage` (абстрактный) → `StandardBaggage`,
`OversizeBaggage`, `FragileBaggage` (final); норма провоза — `BaggageNorm`,
спецификация негабарита — `EquipmentSpec`.

| Элемент | Где | Как демонстрируется |
|---|---|---|
| абстрактный класс | `BaseBaggage` | чисто виртуальные `ExcessFee()` и `Clone()`; создание объекта невозможно |
| protected | поля `m_tag`, `m_weightKg`, `m_dimsSumCm`, `m_status`, доступ наследников | наследники используют в `ExcessFee`/`Describe`, наружу не отдаются |
| конструкторы | база → наследник в списке инициализации | по выводу: сначала `[Базовый]`, затем наследник |
| виртуальный деструктор | `virtual ~BaseBaggage` | уничтожение через `unique_ptr<BaseBaggage>`: деструктор наследника, затем базы |
| поверхностная копия | `StandardBaggage` (правило нуля) | копия делит `shared_ptr<BaggageTag>`: номера бирок совпадают, правило 2 нарушено |
| глубокая копия | `OversizeBaggage` (правило пяти: copy/move/assign) + виртуальный `Clone()` | у копии новая бирка (генератор номеров) и собственная спецификация |
| переопределение | `StandardBaggage::Describe()` вызывает `BaseBaggage::Describe()`, остальные — без | дополнение vs замена |
| final | `FragileBaggage final` | запрет наследования хрупкого места |
| строки | `Flight::ParseNumber` | `find`, `substr`, сравнение, конкатенация на номере рейса |
| this | `OversizeBaggage::operator=` | защита самоприсваивания, возврат `*this` |
| статические члены | `BaggageTag::GenerateNumber()` | статический счётчик, уникальные номера бирок (правило 2) |
| демонстрация | `cpp/main.cpp` | массив `unique_ptr<BaseBaggage>`, приёмка через базовый указатель, полиморфные сборы |

Эталонный вывод C++-программы — `console_output.txt`.

## ЛР5 — полиморфизм C++ (ветка lab-05-cpp)

| Элемент | Где | Как демонстрируется |
|---|---|---|
| интерфейс `IScannable` (только чисто виртуальные + virtual dtor) | `is_scannable.hpp` | контракт «место можно просканировать по штрих-коду» |
| реализация интерфейса двумя классами | `StandardBaggage`, `OversizeBaggage` | оба умеют `ScanBarcode()` |
| множественное наследование | `OversizeBaggage : BaseBaggage, IScannable` | абстрактный класс из ЛР4 + интерфейс |
| работа через интерфейс | `SortingSystem::RouteToLoading` | не знает конкретных классов, только `IScannable` |
| `dynamic_cast` | `SortingSystem` | только реализующие `IScannable` места уходят на загрузку, `FragileBaggage` — на ручную обработку |
| раннее/позднее связывание | секция 3 вывода | невиртуальный `GetWeightKg()` vs виртуальный `Describe()` через `BaseBaggage&` |
| динамическое конфигурирование | `CheckInDesk` + `IFeePolicy` | стойка хранит `unique_ptr<IFeePolicy>`, `SetFeePolicy()` меняет сбор на ходу: 1500 → 750 → 2500 руб. |
| исключения | `baggage_rule_error.hpp` | `BaggageRuleError : std::logic_error` + `OverweightError`, `FlightCapacityError`, `NotClearedError`, `CheckinClosedError`, `NotOnRouteError`, `DuplicateTagError` |
| try/catch | `main.cpp` | от частного к общему, перехват по `const&`, видно успех и перехват; без `catch (...)` |
| noexcept | деструкторы и move-операции | помечены явно |

Сборка: `cl /nologo /EHsc /utf-8 /std:c++20 cpp\*.cpp /Fe:baggage.exe`, запуск: `chcp 65001`, `baggage.exe`.
Эталонный вывод — `console_output.txt`.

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

## ЛР6 — статический полиморфизм C++ (ветка lab-06-cpp)

| Элемент | Где | Как демонстрируется |
|---|---|---|
| перегрузка методов | `Flight::FindBaggage` | две версии: по номеру бирки (`const std::string&`) и по минимальному весу (`double`); компилятор выбирает по типу аргумента (секции 11) |
| класс-значение с операторами | `rubles.hpp` | `Rubles` — денежная сумма в копейках: `+`/`+=`, `*` с обеих сторон (`rate * 3` и `3 * rate`), `operator<=>` = default даёт все шесть сравнений (секция 12) |
| составной и бинарный оператор | `Rubles` | `+=` — метод (меняет объект), `+` и `*` — свободные функции-друзья (новая сумма) |
| friend | `operator<<(ostream&, Rubles)` | доступ к закрытым копейкам; класс сам объявляет друга — инкапсуляция не нарушена |
| вывод иерархии | `operator<<(ostream&, const BaseBaggage&)` | свободная функция поручает работу виртуальному `Describe()` — печатается настоящий тип (секции 11, 15) |
| operator== | `BaseBaggage::operator==` | места равны, если совпадает номер бирки (правило 2); `operator!=` выводится компилятором из `==` (секция 13) |
| шаблонная функция | `math_utils.hpp` | `Percent<T>` (заполняемость отсека, доля мест со сбором); ограничение концептом `Numeric = std::integral \|\| std::floating_point` (секция 14) |
| шаблонный класс | `baggage_batch.hpp` | `Batch<T>` — партия мест багажа, ограничение `std::derived_from<T, BaseBaggage>`; обычные методы (`Add`, `Size`, `operator[]`, `CountFeeCharged`, `ReleaseAll`) + шаблонный метод `TakeAll<U>` с ограничением `std::derived_from<U, T>` |
| два типа-аргумента | секция 15 | `Batch<BaseBaggage>` и `Batch<StandardBaggage>`; `sortingBatch.TakeAll(checkinBatch)` — перенос партии обычных мест в общую |
| концепты отклоняют тип при компиляции | закомментированные вызовы в `main.cpp` | `Percent(std::string...)`, `Percent(Rubles...)`, `checkinBatch.TakeAll(sortingBatch)` — с текстами ошибок MSVC в отчёте |

Вызовы с недопустимыми типами закомментированы в `main.cpp` (сообщения компилятора
приведены в отчёте): концепт отклоняет неподходящий тип сразу на месте вызова.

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
