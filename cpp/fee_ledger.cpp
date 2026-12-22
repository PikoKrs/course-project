#include "fee_ledger.hpp"

#include <algorithm>
#include <iostream>
#include <numeric>
#include <utility>

namespace baggage
{

FeeLedger::FeeLedger(double freeAllowanceKg)
    : m_freeAllowanceKg{ freeAllowanceKg }
    , m_entries{}
{
}

void FeeLedger::SetAllowance(double freeAllowanceKg) noexcept
{
    m_freeAllowanceKg = freeAllowanceKg;
}

void FeeLedger::RecordFee(const std::string& tagNumber, Rubles fee)
{
    m_entries[tagNumber] += fee;
}

std::size_t FeeLedger::CountOverweight(const std::vector<const BaseBaggage*>& pieces) const
{
    return std::ranges::count_if(pieces, [this](const BaseBaggage* piece) {
        return piece->GetWeightKg() > m_freeAllowanceKg; // захват [this]: this->m_freeAllowanceKg
    });
}

Rubles FeeLedger::Total() const
{
    // Суммы значений справочника: ключи в подсчёте не участвуют (entry.second).
    return std::accumulate(m_entries.begin(), m_entries.end(), Rubles{},
                           [](Rubles sum, const auto& entry) { return sum + entry.second; });
}

void FeeLedger::Print() const
{
    std::cout << "  Ведомость сборов (std::map, обход по порядку ключей):\n";
    std::ranges::for_each(m_entries, [](const auto& entry) {
        const auto& [tag, fee] = entry; // структурное связывание
        std::cout << "    " << tag << ": " << fee << "\n";
    });
}

} // namespace baggage
