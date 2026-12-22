# Курсовой проект «Проектирование автоматизированной системы контроля и обработки багажа авиапассажиров»

Выполнил: Кривов Д. Р., группа ПИ-53, вариант 98.
Языки проекта: **C++** и **Java**.

Проект развивается через лабораторные работы ЛР2–ЛР6: каждая работа — следующий
этап одного и того же приложения по описанию предметной области
(приём, досмотр, сортировка, загрузка и выдача багажа авиапассажиров).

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

## ЛР7 ч.1 — контейнеры, алгоритмы и лямбда-функции C++ (ветка lab-07-cpp)

Стандарт C++20. В коде нет ни одного `new`/`delete` — контейнеры владеют объектами
сами; там, где есть подходящий алгоритм, ручных циклов нет.

| Элемент | Где | Как демонстрируется |
|---|---|---|
| `std::array` | секция 16 | ставки сбора за кг перевеса по классам обслуживания (`EXCESS_RATES`): три значения, всегда три, размер известен при компиляции |
| `std::vector<unique_ptr<BaseBaggage>>` | секция 17 | фонд мест багажа: базовый и все производные классы в одном контейнере; вектор владеет местами (массив из п. 12 ЛР4 переведён в `vector` ещё в ЛР6) |
| `std::list` | секция 16 | очередь на досмотр: вставка в середину перед найденным элементом и удаление из середины (`find` + `insert`/`erase`) |
| `std::map` | `fee_ledger.hpp/.cpp` | ведомость сборов «бирка -> сумма»: `operator[]` создаёт запись, обход по порядку ключей (бирки по алфавиту) |
| `std::span` | `baggage_algo.hpp` | `TotalFees(std::span<const Rubles>)` — одна функция принимает вектор, `array` и часть вектора, ничего не копируя |
| `std::ranges::sort` | секция 17 | фонд по весу, правило сравнения — лямбда («левый строго меньше правого?») |
| `min_element` / `max_element` | секция 17 | самое лёгкое и самое тяжёлое место, проекция — какое поле сравнивать |
| `find` / `find_if` | секции 16, 17 | `find` — бирка в очереди через `operator==`; `find_if` — первое место со сбором (виртуальный `ExcessFee`) |
| `copy` + представления | секция 18 | подборка негабарита: `filter \| transform` (наблюдатели `const BaseBaggage*`) + `copy` с `back_inserter` |
| `erase_if` | секция 18 | хрупкие места убраны из фонда одной функцией (C++20-замена пары `remove_if` + `erase`) |
| `transform` | секции 18, 19 | сбор по каждому месту фонда; описания оплат в `std::vector<Rubles>` |
| `any_of` | секция 17 | есть ли место тяжелее абсолютного предела 32 кг |
| `views::filter`, `views::transform` | секция 18 | бирки мест со сбором — ленивая цепочка представлений, без копий, вычисление при обходе |
| `std::variant` + `std::visit` | `fee_payment.hpp`, секция 19 | оплата сбора: `Cash`/`Card`/`Waiver` в одном `FeePayment`; обработка через `visit` + шаблон `Overloaded`; `get_if` без исключений |
| лямбды в алгоритмах | секции 16-22 | условия поиска/фильтрации/удаления, компараторы и проекции — лямбда-функции |
| захват по значению/по ссылке | секция 20 | лимит меняется после создания лямбд: `[limitKg]` помнит копию 23 кг, `[&limitKg]` видит 20 кг — вывод различается |
| захват `[this]` | `FeeLedger::CountOverweight` | лямбда в методе читает поле `m_freeAllowanceKg` через захват `this` |
| `std::function` в поле | `fee_calculator.hpp/.cpp`, секция 21 | правило сбора — лямбда в поле; `SetRule` меняет поведение другой лямбдой (сравнение с `IFeePolicy` из ЛР5 — в отчёте) |
| обобщённая лямбда | `printAll`, секция 22; `PaymentAmount` | параметр `auto` — один код для `vector<Rubles>` и `list<string>`; в `std::visit` — с `if constexpr (requires { ... })`; `[]<typename T>(const vector<T>&)` — именованный параметр шаблона |

Сборка: `cl /nologo /EHsc /utf-8 /std:c++20 cpp\*.cpp /Fe:baggage.exe`, запуск: `chcp 65001`, `baggage.exe`.
Эталонный вывод — `console_output.txt`.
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
