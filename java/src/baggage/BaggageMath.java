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
}
