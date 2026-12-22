#pragma once

#include "rubles.hpp"

#include <numeric>
#include <span>

namespace baggage
{

// ЛР7. Сумма сборов: параметр std::span<const Rubles> — «окно» на чужие элементы
// (указатель на начало и длина). Функция принимает и std::vector, и std::array, и их часть:
// ничего не копирует, ничем не владеет. Список не подходит: его элементы лежат не подряд.
// Сложение элементов поручено алгоритму std::accumulate — он вызовет operator+ у Rubles.
[[nodiscard]] inline Rubles TotalFees(std::span<const Rubles> amounts)
{
    return std::accumulate(amounts.begin(), amounts.end(), Rubles{});
}

} // namespace baggage
