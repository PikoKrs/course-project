#pragma once

#include "base_baggage.hpp"
#include "baggage_norm.hpp"
#include "rubles.hpp"

#include <functional>

namespace baggage
{

// ЛР7. Правило расчёта сбора — поле std::function: хранит что угодно вызываемое
// (лямбду, обычную функцию, функциональный объект) с сигнатурой (место, норма) -> сумма.
// В ЛР5 правило было объектом поведения IFeePolicy — отдельный класс на каждое правило;
// здесь правило задаётся лямбдой прямо в месте использования и меняется другой лямбдой:
// новое правило — новая лямбда, без нового класса и без правки иерархии.
class FeeCalculator
{
public:
    using FeeRule = std::function<Rubles(const BaseBaggage&, const BaggageNorm&)>;

    // Правило обязательно задаётся в конструкторе: пустой std::function при вызове
    // бросил бы std::bad_function_call.
    explicit FeeCalculator(FeeRule rule);

    // Смена поведения: просто ещё одна лямбда.
    void SetRule(FeeRule rule);

    [[nodiscard]] Rubles FeeFor(const BaseBaggage& piece, const BaggageNorm& norm) const;

private:
    FeeRule m_rule;
};

} // namespace baggage
