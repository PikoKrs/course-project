#include "fee_calculator.hpp"

#include <utility>

namespace baggage
{

FeeCalculator::FeeCalculator(FeeRule rule)
    : m_rule{ std::move(rule) }
{
}

void FeeCalculator::SetRule(FeeRule rule)
{
    m_rule = std::move(rule);
}

Rubles FeeCalculator::FeeFor(const BaseBaggage& piece, const BaggageNorm& norm) const
{
    // Вызов сохранённого правила: у std::function — operator() от переданных аргументов.
    return m_rule(piece, norm);
}

} // namespace baggage
