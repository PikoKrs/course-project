#pragma once

#include <concepts>
#include <stdexcept>

namespace baggage
{

// Концепт: тип — целое или число с плавающей точкой.
template <typename T>
concept Numeric = std::integral<T> || std::floating_point<T>;

// Доля части в целом, в процентах: заполняемость отсека рейса, доля мест со сбором.
// Одна формула для разных числовых типов — компилятор создаёт Percent<int> и Percent<double>.
template <Numeric T>
[[nodiscard]] double Percent(T part, T whole)
{
    if (whole == T{ 0 })
    {
        throw std::invalid_argument{ "Percent: целое равно нулю, деление невозможно" };
    }
    return 100.0 * static_cast<double>(part) / static_cast<double>(whole);
}

} // namespace baggage
