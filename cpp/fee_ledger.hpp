#pragma once

#include "base_baggage.hpp"
#include "rubles.hpp"

#include <map>
#include <string>
#include <vector>

namespace baggage
{

// ЛР7. Ведомость сборов за сверхнорматив. Справочник «бирка -> сумма» — std::map:
// поиск, вставка и удаление по ключу за логарифм, обход идёт по порядку ключей,
// поэтому бирки печатаются по алфавиту. Льготный лимит веса методы читают лямбдой
// с захватом [this] — лямбда создаётся и вызывается внутри метода, пережить объект она не может.
class FeeLedger
{
public:
    explicit FeeLedger(double freeAllowanceKg);

    void SetAllowance(double freeAllowanceKg) noexcept;

    // Начислить сбор: operator[] создаёт запись с Rubles{}, если бирки ещё нет, затем +=.
    void RecordFee(const std::string& tagNumber, Rubles fee);

    // Сколько мест тяжелее льготного лимита: лямбда захватывает this и через него
    // видит поле m_freeAllowanceKg (эквивалент this->m_freeAllowanceKg).
    [[nodiscard]] std::size_t CountOverweight(const std::vector<const BaseBaggage*>& pieces) const;

    [[nodiscard]] Rubles Total() const;

    // Обход справочника: бирки по порядку ключей, структурное связывание «ключ — значение».
    void Print() const;

private:
    double m_freeAllowanceKg;
    std::map<std::string, Rubles> m_entries;
};

} // namespace baggage
