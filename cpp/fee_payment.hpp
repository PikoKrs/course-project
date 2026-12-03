#pragma once

#include "rubles.hpp"

#include <sstream>
#include <string>
#include <variant>

namespace baggage
{

// ЛР7. Способы оплаты сбора за сверхнорматив: наличными, картой или списанием —
// например, сотруднику авиакомпании. У каждого способа свои данные.
struct Cash
{
    Rubles amount{};
};

struct Card
{
    Rubles amount{};
    std::string lastDigits{};
};

struct Waiver
{
    std::string reason{};
};

// Значение оплаты — ровно один из перечисленных способов: std::variant хранит
// значение одного типа, перепутать способы нельзя (variant или иерархия классов:
// набор видов фиксирован, операции добавляются — каждый новый visit, классы не меняются).
using FeePayment = std::variant<Cash, Card, Waiver>;

// Небольшой шаблон, собирающий несколько лямбд в один объект: наследование приносит
// все их operator(), using-объявление делает их перегрузками одного имени.
// Лямбда — функциональный объект безымянного класса, поэтому наследоваться от неё можно.
template <typename... Handlers>
struct Overloaded : Handlers...
{
    using Handlers::operator()...;
};

// Дедукционный гид: типы параметров шаблона выводятся из списка переданных лямбд.
template <typename... Handlers>
Overloaded(Handlers...) -> Overloaded<Handlers...>;

// Описание способа оплаты: std::visit вызывает лямбду с тем типом, который сейчас
// хранится в варианте. Не обработать один из типов нельзя — программа не скомпилируется;
// цепочка if по полю-флагу такой проверки на этапе компиляции не даёт.
[[nodiscard]] inline std::string PaymentDescribe(const FeePayment& payment)
{
    return std::visit(Overloaded{
                          [](const Cash& cash) {
                              std::ostringstream out;
                              out << "оплата наличными: " << cash.amount;
                              return out.str();
                          },
                          [](const Card& card) {
                              std::ostringstream out;
                              out << "оплата картой *" << card.lastDigits << ": " << card.amount;
                              return out.str();
                          },
                          [](const Waiver& waiver) {
                              return "сбор списан: " + waiver.reason;
                          },
                      },
                      payment);
}

// Сумма, поступившая в кассу. Обобщённая лямбда: один обработчик с параметром auto
// обслуживает все варианты, у которых есть поле amount; для Waiver ветка с += отбрасывается
// проверкой requires ещё при компиляции — генерация кода для неё не происходит.
[[nodiscard]] inline Rubles PaymentAmount(const FeePayment& payment)
{
    Rubles paid{};
    std::visit(
        [&paid](const auto& concrete) {
            if constexpr (requires { concrete.amount; })
            {
                paid += concrete.amount;
            }
        },
        payment);
    return paid;
}

} // namespace baggage
