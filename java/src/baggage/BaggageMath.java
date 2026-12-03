package baggage;

/**
 * Шаблонные вычисления над местами багажа.
 *
 * Обобщённый метод с ограничением типа: <T extends Number> разрешает вызывать
 * doubleValue(). Примитив int при вызове упаковывается в Integer автоматически.
 */
public final class BaggageMath {

    private BaggageMath() {
    }

    public static <T extends Number> double percent(T part, T whole) {
        if (whole.doubleValue() == 0.0) {
            throw new IllegalArgumentException("percent: целое равно нулю, деление невозможно");
        }
        return 100.0 * part.doubleValue() / whole.doubleValue();
    }

    /**
     * ЛР7 ч.2. Аналог обобщённой лямбды из ч. 1: у лямбды в Java один конкретный
     * тип параметра, обобщённый код пишется обобщённым методом <T>.
     */
    public static <T> void printAll(Iterable<T> items) {
        System.out.println(" " + queueLine(items));
    }

    /** Элементы любого контейнера одной строкой через пробел. */
    public static <T> String queueLine(Iterable<T> items) {
        StringBuilder line = new StringBuilder();
        for (T item : items) {
            line.append(' ').append(item);
        }
        return line.toString();
    }
}
