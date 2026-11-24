package baggage;

/**
 * Денежная сумма сбора за сверхнорматив.
 *
 * Java не перегружает операторы: вместо + и * — методы plus() и times();
 * сравнение — compareTo() (ЛР5), равенство и вывод record создаёт сам
 * (equals/hashCode — ЛР4, toString() — ЛР3).
 */
public record Rubles(long kopecks) implements Comparable<Rubles> {

    /** Перегруженный конструктор вызывает канонический через this(...). */
    public Rubles(long rubles, int kopecks) {
        this(rubles * 100 + kopecks);
    }

    public static Rubles ofRubles(long rubles) {
        return new Rubles(rubles, 0);
    }

    /** Вместо operator+ (новая сумма, операнды равноправны). */
    public Rubles plus(Rubles other) {
        return new Rubles(kopecks + other.kopecks);
    }

    /** Вместо operator*. */
    public Rubles times(int count) {
        return new Rubles(kopecks * count);
    }

    @Override
    public int compareTo(Rubles other) {
        return Long.compare(kopecks, other.kopecks);
    }

    @Override
    public String toString() {
        return String.format("%d,%02d руб.", kopecks / 100, kopecks % 100);
    }
}
