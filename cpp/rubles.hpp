#pragma once

#include <compare>
#include <iomanip>
#include <ostream>

namespace baggage
{

// Денежная сумма сбора за сверхнорматив: хранится в копейках,
// чтобы суммы складывались, умножались на число и сравнивались, как числа.
// Класс-значение: арифметика возвращает новую сумму, а не меняет операнды.
class Rubles
{
public:
    Rubles() = default;

    explicit Rubles(long long rubles, int kopecks = 0)
        : m_kopecks{ rubles * 100 + kopecks }
    {
    }

    // Составное присваивание — метод: меняет сам объект и возвращает ссылку на него.
    Rubles& operator+=(Rubles other)
    {
        m_kopecks += other.m_kopecks;
        return *this;
    }

    // Бинарные операторы — свободные функции-друзья: создаётся новая сумма,
    // оба операнда равноправны.
    friend Rubles operator+(Rubles left, Rubles right)
    {
        left += right;
        return left;
    }

    friend Rubles operator*(Rubles price, int count)
    {
        price.m_kopecks *= count;
        return price;
    }

    // Чтобы работал и 12 * rate
    friend Rubles operator*(int count, Rubles price)
    {
        return price * count;
    }

    // Все шесть сравнений сразу: ==, !=, <, <=, >, >=
    auto operator<=>(const Rubles&) const = default;

    // Оператор вывода не может быть методом Rubles: его левый операнд — поток.
    // Закрытые копейки доступны, потому что класс сам объявил функцию другом.
    friend std::ostream& operator<<(std::ostream& out, Rubles money)
    {
        return out << money.m_kopecks / 100 << "," << std::setw(2) << std::setfill('0')
                   << money.m_kopecks % 100 << std::setfill(' ') << " руб.";
    }

private:
    long long m_kopecks{ 0 };
};

} // namespace baggage
