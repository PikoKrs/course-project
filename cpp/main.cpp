#include "baggage_algo.hpp"
#include "baggage_batch.hpp"
#include "base_baggage.hpp"
#include "baggage_rule_error.hpp"
#include "check_in_desk.hpp"
#include "fee_calculator.hpp"
#include "fee_ledger.hpp"
#include "fee_payment.hpp"
#include "fee_policies.hpp"
#include "fragile_baggage.hpp"
#include "flight.hpp"
#include "math_utils.hpp"
#include "oversize_baggage.hpp"
#include "rubles.hpp"
#include "sorting_system.hpp"
#include "standard_baggage.hpp"

#include <algorithm>
#include <array>
#include <cstdlib>
#include <iostream>
#include <list>
#include <memory>
#include <ranges>
#include <string>
#include <vector>

namespace
{

void ShowCaught(const baggage::BaggageRuleError& error)
{
    std::cout << "  Перехвачено BaggageRuleError: " << error.what() << "\n";
}

} // namespace

int main()
{
    std::system("chcp 65001 >nul");

    std::cout << "=== ЛР6. Статический полиморфизм: перегрузка, операторы, шаблоны, концепты ===\n\n";

    std::cout << "--- 1. Норма провоза и разбор номера рейса ---\n";
    baggage::BaggageNorm norm;
    baggage::Flight::ParseNumber("S7-402");

    std::cout << "\n--- 2. Приёмка: успех и OverweightError (правило 4) ---\n";
    std::vector<std::unique_ptr<baggage::BaseBaggage>> loadout;
    loadout.push_back(std::make_unique<baggage::StandardBaggage>("БАГ-240100", "09.11.2026", 18.0, 55.0, 38.0, 22.0));
    loadout.push_back(std::make_unique<baggage::OversizeBaggage>("БАГ-240101", "09.11.2026", 22.0, 150.0, 40.0, 25.0,
                                                                 "велосипед", 180.0));
    loadout.push_back(std::make_unique<baggage::FragileBaggage>("БАГ-240102", "09.11.2026", 12.0, 45.0, 35.0, 25.0));
    try
    {
        for (const std::unique_ptr<baggage::BaseBaggage>& piece : loadout)
        {
            piece->AcceptAtCheckIn(norm);
        }
        std::cout << "  Все три места приняты без нарушений\n";
    }
    catch (const baggage::OverweightError& error)
    {
        std::cout << "  Перехвачен OverweightError (вес " << error.GetWeightKg() << " кг): " << error.what() << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    try
    {
        std::cout << "  Попытка приёма места весом 35 кг:\n";
        baggage::StandardBaggage heavy{ "БАГ-240103", "09.11.2026", 35.0, 60.0, 45.0, 30.0 };
        heavy.AcceptAtCheckIn(norm);
    }
    catch (const baggage::OverweightError& error)
    {
        std::cout << "  Перехвачен OverweightError (вес " << error.GetWeightKg() << " кг): " << error.what() << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    std::cout << "\n--- 3. Раннее и позднее связывание ---\n";
    baggage::BaseBaggage& piece = *loadout[0];
    std::cout << "Невиртуальный GetWeightKg() по указателю BaseBaggage* (раннее связывание, тип указателя — база): "
              << piece.GetWeightKg() << " кг\n";
    std::cout << "Виртуальный Describe() по той же ссылке (позднее связывание, тип объекта — StandardBaggage):\n  "
              << piece.Describe() << "\n";

    std::cout << "\n--- 4. Рейс: AddBaggage, CheckinClosedError, FlightCapacityError ---\n";
    baggage::Flight flight{ "S7-402", "Барнаул", "Москва", 2, 80.0 };
    std::shared_ptr<baggage::BaseBaggage> checked = std::make_shared<baggage::StandardBaggage>(
        baggage::BaggageTag::GenerateNumber(), "09.11.2026", 19.5, 50.0, 40.0, 20.0);
    checked->AcceptAtCheckIn(norm);
    try
    {
        flight.AddBaggage(checked);
        std::cout << "  Успех: место назначено на рейс\n";

        flight.CloseCheckIn();
        std::cout << "  Попытка добавить место после закрытия регистрации:\n";
        flight.AddBaggage(checked);
    }
    catch (const baggage::CheckinClosedError& error)
    {
        std::cout << "  Перехвачен CheckinClosedError (рейс " << error.GetFlightNumber() << "): " << error.what()
                  << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    baggage::Flight capacityProbe{ "S7-999", "Барнаул", "Томск", 1, 80.0 };
    std::shared_ptr<baggage::BaseBaggage> firstPlace = std::make_shared<baggage::StandardBaggage>(
        baggage::BaggageTag::GenerateNumber(), "09.11.2026", 15.0, 60.0, 40.0, 20.0);
    std::shared_ptr<baggage::BaseBaggage> secondPlace = std::make_shared<baggage::StandardBaggage>(
        baggage::BaggageTag::GenerateNumber(), "09.11.2026", 16.0, 60.0, 40.0, 20.0);
    try
    {
        capacityProbe.AddBaggage(firstPlace);
        std::cout << "  Попытка добавить второе место в отсек на 1 место:\n";
        capacityProbe.AddBaggage(secondPlace);
    }
    catch (const baggage::FlightCapacityError& error)
    {
        std::cout << "  Перехвачен FlightCapacityError (рейс " << error.GetFlightNumber() << "): " << error.what()
                  << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    std::cout << "\n--- 5. NotOnRouteError (правило 8) ---\n";
    try
    {
        flight.Assign(*loadout[0], "S7-402 / S7-210");
        std::cout << "  Попытка назначить место на рейс вне маршрута билета:\n";
        baggage::Flight wrongFlight{ "S7-777", "Новосибирск", "Сочи", 3, 90.0 };
        wrongFlight.Assign(*loadout[0], "S7-402 / S7-210");
    }
    catch (const baggage::NotOnRouteError& error)
    {
        std::cout << "  Перехвачен NotOnRouteError (рейс " << error.GetFlightNumber() << "): " << error.what() << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    std::cout << "\n--- 6. NotClearedError (правила 5-6): загрузка без досмотра ---\n";
    try
    {
        flight.LoadManifest();
    }
    catch (const baggage::NotClearedError& error)
    {
        std::cout << "  Перехвачен NotClearedError (место " << error.GetTagNumber() << "): " << error.what() << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    std::cout << "  Место багажа " << checked->GetTagNumber() << " проходит досмотр и сортировку, повторная загрузка:\n";
    checked->MarkStatus(baggage::BaggageStatus::eScreening);
    checked->MarkStatus(baggage::BaggageStatus::eSorted);
    try
    {
        flight.LoadManifest();
    }
    catch (const baggage::NotClearedError& error)
    {
        std::cout << "  Перехвачен NotClearedError: " << error.what() << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    std::cout << "\n--- 7. DuplicateTagError (правило 2) ---\n";
    try
    {
        std::cout << "  Попытка оформить бирку с уже выданным номером БАГ-240100:\n";
        baggage::BaggageTag duplicate{ "БАГ-240100", "09.11.2026" };
        duplicate.PrintInfo();
    }
    catch (const baggage::DuplicateTagError& error)
    {
        std::cout << "  Перехвачен DuplicateTagError: " << error.what() << "\n";
    }
    catch (const baggage::BaggageRuleError& error)
    {
        ShowCaught(error);
    }

    std::cout << "\n--- 8. Общий обработчик BaggageRuleError (правило 12 через базовый класс) ---\n";
    try
    {
        loadout[1]->MarkStatus(baggage::BaggageStatus::eAccepted);
    }
    catch (const baggage::BaggageRuleError& error)
    {
        std::cout << "  Частный тип не указан — сработал общий обработчик иерархии:\n";
        ShowCaught(error);
    }

    std::cout << "\n--- 9. Сортировка через IScannable (dynamic_cast) ---\n";
    baggage::SortingSystem sorting;
    sorting.RouteBatchToLoading(loadout);
    std::cout << "FragileBaggage не реализует IScannable — dynamic_cast вернул nullptr, место ушло на ручную обработку\n";

    std::cout << "\n--- 10. Динамическое конфигурирование политики сбора ---\n";
    baggage::CheckInDesk desk{ "N1" };
    baggage::StandardBaggage feeProbe{ "БАГ-240104", "09.11.2026", 26.0, 120.0 };
    feeProbe.AcceptAtCheckIn(norm);
    desk.RegisterPiece(feeProbe);
    desk.SetFeePolicy(std::make_unique<baggage::PromoFeePolicy>());
    desk.RegisterPiece(feeProbe);
    desk.SetFeePolicy(std::make_unique<baggage::OversizeFeePolicy>());
    desk.RegisterPiece(feeProbe);

    std::cout << "\n--- 11. Перегрузка методов: Flight::FindBaggage ---\n";
    baggage::Flight searchFlight{ "S7-211", "Барнаул", "Москва", 3, 80.0 };
    const std::shared_ptr<baggage::BaseBaggage> searchFirst = std::make_shared<baggage::StandardBaggage>(
        "БАГ-240120", "10.11.2026", 21.0, 55.0, 40.0, 25.0);
    const std::shared_ptr<baggage::BaseBaggage> searchSecond = std::make_shared<baggage::StandardBaggage>(
        "БАГ-240121", "10.11.2026", 26.0, 55.0, 40.0, 25.0);
    const std::shared_ptr<baggage::BaseBaggage> searchThird = std::make_shared<baggage::StandardBaggage>(
        "БАГ-240122", "10.11.2026", 14.0, 55.0, 40.0, 25.0);
    searchFlight.AddBaggage(searchFirst);
    searchFlight.AddBaggage(searchSecond);
    searchFlight.AddBaggage(searchThird);

    // Версия по номеру бирки: компилятор выбрал FindBaggage(const std::string&).
    const baggage::BaseBaggage* byTag = searchFlight.FindBaggage("БАГ-240121");
    std::cout << "  FindBaggage(\"БАГ-240121\") — версия по номеру бирки:\n    " << *byTag << "\n";

    // Версия по весу: компилятор выбрал FindBaggage(double).
    const baggage::BaseBaggage* byWeight = searchFlight.FindBaggage(25.0);
    std::cout << "  FindBaggage(25.0) — версия по минимальному весу:\n    " << *byWeight << "\n";
    std::cout << "  Вывод через operator<<(ostream&, const BaseBaggage&): оператор выбрал компилятор,\n"
                 "  описание настоящего типа выбрал виртуальный Describe()\n";

    std::cout << "\n--- 12. Класс Rubles: операторы +, +=, *, <=> ---\n";
    const baggage::Rubles perKgRate{ 500 };               // ставка сбора за кг перевеса
    const baggage::Rubles overweightFee = perKgRate * 3;  // 3 кг перевеса у места 26 кг
    const baggage::Rubles oversizeFee{ 2500 };            // фиксированный сбор за негабарит
    baggage::Rubles totalFee = overweightFee + oversizeFee;
    std::cout << "  Сбор за перевес 3 кг: " << overweightFee << "\n";
    std::cout << "  Сбор за негабарит: " << oversizeFee << "\n";
    totalFee += baggage::Rubles{ 100 };                   // суточный сбор за хранение
    std::cout << "  Итого со сбором за хранение: " << totalFee << "\n";
    std::cout << std::boolalpha;
    std::cout << "  oversizeFee < totalFee: " << (oversizeFee < totalFee) << "\n";
    std::cout << "  overweightFee == Rubles{1500}: " << (overweightFee == baggage::Rubles{ 1500 }) << "\n";
    std::cout << "  Акция 3 * Rubles{250}: " << 3 * baggage::Rubles{ 250 } << "\n";
    std::cout << "  friend operator<< печатает закрытые копейки: " << baggage::Rubles{ 10, 5 } << "\n";

    std::cout << "\n--- 13. operator== на BaseBaggage (равенство по номеру бирки) ---\n";
    baggage::StandardBaggage original{ "БАГ-240124", "10.11.2026", 20.0, 55.0, 40.0, 25.0 };
    baggage::StandardBaggage shallowCopy{ original }; // поверхностная копия делит бирку (ЛР4)
    baggage::StandardBaggage otherPiece{ "БАГ-240125", "10.11.2026", 20.0, 55.0, 40.0, 25.0 };
    std::cout << "  Оригинал == поверхностная копия (одна бирка): " << (original == shallowCopy) << "\n";
    std::cout << "  Оригинал == другое место (другая бирка): " << (original == otherPiece) << "\n";
    std::cout << "  Оригинал != поверхностная копия: " << (original != shallowCopy) << "\n";

    std::cout << "\n--- 14. Шаблонная функция Percent с концептом Numeric ---\n";
    const double holdLoadKg = 60.0;
    const double holdLimitKg = 80.0;
    std::cout << "  Заполняемость отсека: " << baggage::Percent(holdLoadKg, holdLimitKg)
              << " % (создана Percent<double>)\n";
    std::cout << "  Доля мест со сбором за перевес: " << baggage::Percent(1, 3)
              << " % (создана Percent<int>)\n";
    // Вызов с недопустимым типом закомментирован: концепт Numeric отклоняет его при компиляции.
    // baggage::Percent(std::string{ "3" }, std::string{ "12" });
    // baggage::Percent(baggage::Rubles{ 3 }, baggage::Rubles{ 12 });

    std::cout << "\n--- 15. Шаблонный класс Batch: партия мест багажа ---\n";
    baggage::Batch<baggage::BaseBaggage> sortingBatch{ "Сортировочная партия" };
    {
        baggage::Batch<baggage::StandardBaggage> checkinBatch{ "Партия обычных мест" };
        checkinBatch.Add(std::make_unique<baggage::StandardBaggage>("БАГ-240126", "10.11.2026", 18.0, 50.0, 40.0, 30.0));
        checkinBatch.Add(std::make_unique<baggage::StandardBaggage>("БАГ-240127", "10.11.2026", 27.0, 50.0, 40.0, 30.0));
        std::cout << "  Партия \"" << checkinBatch.Title() << "\": мест " << checkinBatch.Size()
                  << ", со сбором за сверхнорматив: " << checkinBatch.CountFeeCharged(norm) << "\n";
        std::cout << "  checkinBatch[1] — StandardBaggage& без dynamic_cast: бирка " << checkinBatch[1].GetTagNumber()
                  << ", перевес " << checkinBatch[1].GetWeightKg() - norm.GetMaxWeightKg() << " кг\n";
        sortingBatch.TakeAll(checkinBatch); // U = StandardBaggage — наследник BaseBaggage
        // Не компилируется: U = BaseBaggage — не наследник StandardBaggage,
        // ограничение std::derived_from<U, T> шаблонного метода не выполнено.
        // checkinBatch.TakeAll(sortingBatch);
    }
    sortingBatch.Add(std::make_unique<baggage::OversizeBaggage>("БАГ-240128", "10.11.2026", 22.0, 150.0, 40.0, 25.0,
                                                                "лыжи", 170.0));
    std::cout << "  В партии \"" << sortingBatch.Title() << "\" мест разных типов: " << sortingBatch.Size()
              << ", со сбором: " << sortingBatch.CountFeeCharged(norm) << "\n";
    for (std::size_t i = 0; i < sortingBatch.Size(); ++i)
    {
        std::cout << "    " << sortingBatch[i] << "\n";
    }

    // =========================================================================
    // ЛР7. Контейнеры, алгоритмы и лямбда-функции (секции 16-22)
    // =========================================================================

    // Обобщённая лямбда: параметр auto делает её шаблоном — operator()
    // инстанцируется под каждый тип контейнера (подробно — секция 22).
    const auto printAll = [](const auto& container) {
        std::ranges::for_each(container, [](const auto& element) {
            std::cout << element << " ";
        });
        std::cout << "\n";
    };

    std::cout << "\n--- 16. Контейнеры: std::array, std::list, std::map, std::span ---\n";

    // std::array: ставка сбора за кг перевеса по классам обслуживания — три значения,
    // всегда три, размер известен при компиляции; доступ по номеру бесплатный.
    enum class CabinClass
    {
        eEconomy,
        eBusiness,
        eFirst,
    };
    const std::array<baggage::Rubles, 3> EXCESS_RATES{ baggage::Rubles{ 500 }, baggage::Rubles{ 250 },
                                                       baggage::Rubles{ 0 } };
    const auto excessRate = [EXCESS_RATES](CabinClass cabin) { // захват массива по значению (копия)
        return EXCESS_RATES[static_cast<std::size_t>(cabin)];
    };
    std::cout << "  Ставка сбора за кг перевеса (std::array): эконом " << excessRate(CabinClass::eEconomy)
              << ", бизнес " << excessRate(CabinClass::eBusiness) << ", первый класс "
              << excessRate(CabinClass::eFirst) << "\n";

    // std::list: очередь на досмотр — места встают в конец, вставка и удаление
    // в середине очереди не сдвигают остальные элементы.
    std::list<std::string> screeningQueue{ "БАГ-240160", "БАГ-240161", "БАГ-240162" };
    std::cout << "  Очередь на досмотр (std::list): ";
    printAll(screeningQueue);

    // std::find: поиск элемента, равного заданному, — через operator== строк.
    auto queuePos = std::ranges::find(screeningQueue, std::string{ "БАГ-240161" });
    if (queuePos != screeningQueue.end())
    {
        screeningQueue.insert(queuePos, "БАГ-240163"); // вставка перед найденным элементом
        std::cout << "  БАГ-240163 вставлен перед БАГ-240161: ";
        printAll(screeningQueue);
    }

    queuePos = std::ranges::find(screeningQueue, std::string{ "БАГ-240161" }); // итератор получен заново
    if (queuePos != screeningQueue.end())
    {
        screeningQueue.erase(queuePos); // досмотр завершён — выход из середины очереди
    }
    std::cout << "  БАГ-240161 прошёл досмотр и выбыл: ";
    printAll(screeningQueue);

    // std::map: ведомость сборов «бирка -> сумма» (класс FeeLedger): operator[]
    // создаёт запись, если бирки ещё нет, затем +=; обход по порядку ключей.
    baggage::FeeLedger ledger{ 23.0 };
    ledger.RecordFee("БАГ-240161", baggage::Rubles{ 1500 });
    ledger.RecordFee("БАГ-240163", baggage::Rubles{ 2500 });
    ledger.RecordFee("БАГ-240160", baggage::Rubles{ 300 });
    ledger.Print();
    std::cout << "  Итого по ведомости: " << ledger.Total() << "\n";

    // std::span: одна функция суммы принимает и вектор, и std::array, и часть вектора —
    // окно на чужие элементы: без копирования и без владения.
    std::vector<baggage::Rubles> collectedFees{ baggage::Rubles{ 1500 }, baggage::Rubles{ 2500 },
                                                baggage::Rubles{ 300 } };
    std::cout << "  TotalFees(вектор сборов):       " << baggage::TotalFees(collectedFees) << "\n";
    std::cout << "  TotalFees(первые два сбора):    " << baggage::TotalFees(std::span{ collectedFees }.first(2))
              << "\n";
    std::cout << "  TotalFees(std::array тарифов):  " << baggage::TotalFees(EXCESS_RATES) << "\n";

    std::cout << "\n--- 17. Алгоритмы: сортировка, минимум/максимум, поиск ---\n";

    // Фонд мест багажа: объекты базового и производного классов в одном векторе —
    // умные указатели на базу; вектор владеет местами, new/delete не нужны.
    // Массив объектов из п. 12 ЛР4 переведён в std::vector ещё в ЛР6.
    std::vector<std::unique_ptr<baggage::BaseBaggage>> fund;
    fund.push_back(std::make_unique<baggage::StandardBaggage>("БАГ-240170", "16.11.2026", 21.5, 117.0));
    fund.push_back(std::make_unique<baggage::OversizeBaggage>("БАГ-240171", "16.11.2026", 24.0, 218.0, "велосипед",
                                                              180.0));
    fund.push_back(std::make_unique<baggage::StandardBaggage>("БАГ-240172", "16.11.2026", 26.5, 125.0));
    fund.push_back(std::make_unique<baggage::FragileBaggage>("БАГ-240173", "16.11.2026", 11.0, 106.0));
    fund.push_back(std::make_unique<baggage::StandardBaggage>("БАГ-240174", "16.11.2026", 14.5, 112.0));

    // std::ranges::sort: порядок по весу задаёт лямбда («левый строго меньше правого?»);
    // operator< у мест багажа не определён — правило сравнения обязательно.
    std::ranges::sort(fund, [](const std::unique_ptr<baggage::BaseBaggage>& left,
                               const std::unique_ptr<baggage::BaseBaggage>& right) {
        return left->GetWeightKg() < right->GetWeightKg();
    });
    std::cout << "  Фонд после сортировки по весу:\n";
    std::ranges::for_each(fund, [](const std::unique_ptr<baggage::BaseBaggage>& piece) {
        std::cout << "    " << piece->GetTagNumber() << " — " << piece->GetWeightKg() << " кг\n";
    });

    // std::ranges::min_element / max_element: проекция говорит, какое поле сравнивать.
    const auto weightOf = [](const std::unique_ptr<baggage::BaseBaggage>& piece) {
        return piece->GetWeightKg();
    };
    const auto lightest = std::ranges::min_element(fund, {}, weightOf);
    const auto heaviest = std::ranges::max_element(fund, {}, weightOf);
    if (lightest != fund.end() && heaviest != fund.end())
    {
        std::cout << "  Самое лёгкое место: " << (*lightest)->GetTagNumber() << " (" << (*lightest)->GetWeightKg()
                  << " кг), самое тяжёлое: " << (*heaviest)->GetTagNumber() << " (" << (*heaviest)->GetWeightKg()
                  << " кг)\n";
    }

    // std::ranges::find_if: первое место со сбором за сверхнорматив. ExcessFee —
    // виртуальный: сбор считается по настоящему типу (негабарит платит всегда).
    const auto feePaying = std::ranges::find_if(fund, [&norm](const std::unique_ptr<baggage::BaseBaggage>& piece) {
        return piece->ExcessFee(norm) > 0.0;
    });
    if (feePaying != fund.end())
    {
        std::cout << "  Первое место со сбором (find_if): " << (*feePaying)->GetTagNumber() << ", сбор "
                  << baggage::Rubles{ static_cast<long long>((*feePaying)->ExcessFee(norm)) } << "\n";
    }

    // std::ranges::any_of: есть ли место тяжелее абсолютного предела (правило 4: 32 кг).
    const bool overLimit = std::ranges::any_of(fund, [](const std::unique_ptr<baggage::BaseBaggage>& piece) {
        return piece->GetWeightKg() > 32.0;
    });
    std::cout << "  Есть ли место тяжелее 32 кг (any_of): " << overLimit << "\n";

    std::cout << "\n--- 18. Алгоритмы: копирование, удаление, преобразование, представления ---\n";

    // Подборка негабарита: unique_ptr не копируется, поэтому копируем наблюдатели
    // const baggage::BaseBaggage*. Фильтр и преобразование — представление на лету,
    // сам перенос элементов — std::ranges::copy с back_inserter. Фонд живёт дольше
    // подборки — указатели не повиснут (сами места лежат в куче и не переезжают).
    auto oversizeView =
        fund | std::views::filter([](const std::unique_ptr<baggage::BaseBaggage>& piece) {
                  return dynamic_cast<const baggage::OversizeBaggage*>(piece.get()) != nullptr;
              })
        | std::views::transform([](const std::unique_ptr<baggage::BaseBaggage>& piece) {
              return piece.get();
          });
    std::vector<const baggage::BaseBaggage*> oversizePickup;
    std::ranges::copy(oversizeView, std::back_inserter(oversizePickup));
    std::cout << "  Подборка негабарита (copy + filter + transform): " << oversizePickup.size() << " мест\n";
    std::ranges::for_each(oversizePickup, [](const baggage::BaseBaggage* piece) {
        std::cout << "    " << *piece << "\n";
    });

    // std::erase_if: хрупкие места не грузятся автоматикой — убраны из фонда одной
    // функцией (вместо пары remove_if + erase из до-C++20).
    const std::size_t beforeErase = fund.size();
    std::erase_if(fund, [](const std::unique_ptr<baggage::BaseBaggage>& piece) {
        return dynamic_cast<const baggage::FragileBaggage*>(piece.get()) != nullptr;
    });
    std::cout << "  erase_if убрал хрупкие места: " << beforeErase << " -> " << fund.size() << "\n";

    // std::ranges::transform: сбор по каждому месту фонда — вектор денежных сумм.
    std::vector<baggage::Rubles> fundFees;
    std::ranges::transform(fund, std::back_inserter(fundFees),
                           [&norm](const std::unique_ptr<baggage::BaseBaggage>& piece) {
                               return baggage::Rubles{ static_cast<long long>(piece->ExcessFee(norm)) };
                           });
    std::cout << "  Сборы по фонду (transform): ";
    printAll(fundFees);
    std::cout << "  Общая сумма сборов фонда: " << baggage::TotalFees(fundFees) << "\n";

    // Представления std::views: фильтр и преобразование ленивые — ничего не копируют,
    // вычисляются при обходе. Представление смотрит на фонд и не живёт дольше него.
    auto overweightTags =
        fund | std::views::filter([&norm](const std::unique_ptr<baggage::BaseBaggage>& piece) {
                  return piece->ExcessFee(norm) > 0.0;
              })
        | std::views::transform([](const std::unique_ptr<baggage::BaseBaggage>& piece) {
              return piece->GetTagNumber();
          });
    std::cout << "  Бирки мест со сбором (views::filter | views::transform): ";
    std::ranges::for_each(overweightTags, [](const std::string& tag) {
        std::cout << tag << " ";
    });
    std::cout << "\n";

    std::cout << "\n--- 19. std::variant + std::visit: оплата сбора за сверхнорматив ---\n";
    std::vector<baggage::FeePayment> payments{
        baggage::Cash{ baggage::Rubles{ 1500 } },
        baggage::Card{ baggage::Rubles{ 2500 }, "4421" },
        baggage::Waiver{ "сотрудник авиакомпании" },
    };
    std::ranges::for_each(payments, [](const baggage::FeePayment& payment) {
        std::cout << "  " << baggage::PaymentDescribe(payment) << "\n";
    });

    std::vector<baggage::Rubles> received;
    std::ranges::transform(payments, std::back_inserter(received), baggage::PaymentAmount);
    std::cout << "  В кассу поступило: " << baggage::TotalFees(received) << " (списание кассу не пополняет)\n";

    // Достать значение конкретного типа: std::get_if — указатель или nullptr, без исключения.
    const baggage::FeePayment& firstPayment = payments.front();
    if (const baggage::Cash* cash = std::get_if<baggage::Cash>(&firstPayment))
    {
        std::cout << "  std::get_if<Cash>: первая оплата наличными, сумма " << cash->amount << "\n";
    }

    std::cout << "\n--- 20. Захват переменных: по значению, по ссылке, [this] ---\n";
    double limitKg = 23.0;
    // [limitKg] — копия на момент создания лямбды; [&limitKg] — ссылка: лямбда видит
    // текущее значение. Лямбды не переживают limitKg — живут в этой же области.
    auto byValue = [limitKg](const std::unique_ptr<baggage::BaseBaggage>& piece) {
        return piece->GetWeightKg() > limitKg;
    };
    auto byReference = [&limitKg](const std::unique_ptr<baggage::BaseBaggage>& piece) {
        return piece->GetWeightKg() > limitKg;
    };
    limitKg = 20.0; // переменная изменилась ПОСЛЕ создания лямбд
    std::cout << "  Льготный лимит изменён 23 -> 20 кг после создания лямбд\n";
    std::cout << "  Захват по значению — лямбда помнит копию 23 кг, мест тяжелее: "
              << std::ranges::count_if(fund, byValue) << "\n";
    std::cout << "  Захват по ссылке — лямбда видит текущие 20 кг, мест тяжелее: "
              << std::ranges::count_if(fund, byReference) << "\n";

    // Захват [this]: FeeLedger::CountOverweight — метод читает поле объекта лямбдой;
    // лямбда создаётся и вызывается внутри метода, дольше объекта не живёт.
    std::vector<const baggage::BaseBaggage*> fundObservers;
    std::ranges::transform(fund, std::back_inserter(fundObservers),
                           [](const std::unique_ptr<baggage::BaseBaggage>& piece) { return piece.get(); });
    const baggage::FeeLedger ledgerCapture{ 23.0 };
    std::cout << "  FeeLedger::CountOverweight (лимит поля 23 кг): мест тяжелее "
              << ledgerCapture.CountOverweight(fundObservers) << "\n";

    std::cout << "\n--- 21. std::function в поле: правило сбора как лямбда ---\n";
    // Правило задаётся лямбдой прямо в конструкторе — без класса политики из ЛР5.
    baggage::FeeCalculator calculator{ [](const baggage::BaseBaggage& piece, const baggage::BaggageNorm& n) {
        if (piece.GetWeightKg() <= n.GetMaxWeightKg())
        {
            return baggage::Rubles{};
        }
        const double excessKg = piece.GetWeightKg() - n.GetMaxWeightKg();
        return baggage::Rubles{ static_cast<long long>(excessKg * 500.0) };
    } };
    baggage::StandardBaggage ruleProbe{ "БАГ-240180", "16.11.2026", 26.0, 120.0 };
    std::cout << "  Базовое правило (500 руб. за кг перевеса): место 26 кг — сбор "
              << calculator.FeeFor(ruleProbe, norm) << "\n";

    // Поведение заменяется другой лямбдой: акция 250 руб. за кг, но не больше 2000 руб.
    calculator.SetRule([](const baggage::BaseBaggage& piece, const baggage::BaggageNorm& n) {
        if (piece.GetWeightKg() <= n.GetMaxWeightKg())
        {
            return baggage::Rubles{};
        }
        const double excessKg = piece.GetWeightKg() - n.GetMaxWeightKg();
        return std::min(baggage::Rubles{ static_cast<long long>(excessKg * 250.0) }, baggage::Rubles{ 2000 });
    });
    std::cout << "  Акция (250 руб./кг, потолок 2000 руб.): место 26 кг — сбор "
              << calculator.FeeFor(ruleProbe, norm) << "\n";
    baggage::StandardBaggage heavyRuleProbe{ "БАГ-240181", "16.11.2026", 34.0, 130.0 };
    std::cout << "  Акция: место 34 кг (перевес 11 кг, потолок сработал) — сбор "
              << calculator.FeeFor(heavyRuleProbe, norm) << "\n";

    std::cout << "\n--- 22. Обобщённая лямбда: один код для разных контейнеров ---\n";
    std::cout << "  Вектор сборов (std::vector<baggage::Rubles>):   ";
    printAll(fundFees);
    std::cout << "  Очередь досмотра (std::list<std::string>):     ";
    printAll(screeningQueue);
    std::cout << "  Параметр auto: компилятор инстанцировал operator() для двух типов контейнеров\n";

    // Именованный параметр шаблона (C++20): требуем, чтобы аргумент был именно вектором.
    const auto printVector = []<typename T>(const std::vector<T>& values) {
        std::cout << "  printVector: это точно std::vector, элементов " << values.size() << "\n";
    };
    printVector(fundFees);
    // Не скомпилируется: screeningQueue — std::list, ограничение «вектор» не выполнено
    // (сообщение компилятора — в отчёте):
    // printVector(screeningQueue);
    std::cout << "  Обобщённая лямбда в std::visit (PaymentAmount, fee_payment.hpp): "
              << baggage::PaymentAmount(baggage::Cash{ baggage::Rubles{ 750 } })
              << " — Cash посчитан, Waiver был бы пропущен\n";

    std::cout << "\n=== Демонстрация завершена; деструкторы и перемещающие операции — noexcept ===\n";
    return 0;
}
