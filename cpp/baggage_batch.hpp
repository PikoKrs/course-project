#pragma once

#include "base_baggage.hpp"

#include <concepts>
#include <iostream>
#include <memory>
#include <string>
#include <utility>
#include <vector>

namespace baggage
{

// Партия мест багажа (на досмотр, на сортировку). Тип-параметр — класс иерархии багажа:
// ограничение концептом проверяется при компиляции, чужой тип партию не скомпилирует.
// Шаблон целиком живёт в заголовочном файле: компилятор создаёт Batch<T> там, где встретил.
template <typename T>
requires std::derived_from<T, BaseBaggage>
class Batch
{
public:
    explicit Batch(std::string title)
        : m_title{ std::move(title) }
    {
    }

    void Add(std::unique_ptr<T> piece)
    {
        m_pieces.push_back(std::move(piece));
    }

    [[nodiscard]] std::size_t Size() const noexcept
    {
        return m_pieces.size();
    }

    [[nodiscard]] const std::string& Title() const noexcept
    {
        return m_title;
    }

    // Тип известен точно: для Batch<StandardBaggage> возвращается StandardBaggage&,
    // методы наследника доступны без dynamic_cast — выигрыш статического полиморфизма.
    T& operator[](std::size_t index)
    {
        return *m_pieces.at(index); // at проверяет границы
    }

    // Сколько мест партии порождает сбор за сверхнорматив (ExcessFee > 0).
    [[nodiscard]] std::size_t CountFeeCharged(const BaggageNorm& norm) const
    {
        std::size_t count = 0;
        for (const std::unique_ptr<T>& piece : m_pieces)
        {
            if (piece->ExcessFee(norm) > 0.0)
            {
                ++count;
            }
        }
        return count;
    }

    // Отдать все места и остаться пустым.
    [[nodiscard]] std::vector<std::unique_ptr<T>> ReleaseAll() noexcept
    {
        return std::exchange(m_pieces, {});
    }

    // Шаблонный метод: свой параметр U помимо параметра класса T.
    // U обязан быть наследником T: из партии обычных мест нельзя забрать общую партию.
    template <typename U>
    requires std::derived_from<U, T>
    void TakeAll(Batch<U>& other)
    {
        const std::size_t taken = other.Size();
        for (std::unique_ptr<U>& piece : other.ReleaseAll())
        {
            m_pieces.push_back(std::move(piece));
        }
        std::cout << "[Партия] \"" << m_title << "\": приняты " << taken << " мест из партии \"" << other.Title()
                  << "\", теперь мест: " << m_pieces.size() << "\n";
    }

private:
    std::string m_title;
    std::vector<std::unique_ptr<T>> m_pieces;
};

} // namespace baggage
