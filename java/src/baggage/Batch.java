package baggage;

import java.util.ArrayList;
import java.util.List;

/**
 * Партия мест багажа (на досмотр, на сортировку).
 *
 * Обобщение Java с ограничением: <T extends Baggage>. В отличие от шаблона C++
 * класс существует в одной версии: T стирается до ограничения Baggage, поэтому
 * Batch&lt;StandardBaggage&gt; и Batch&lt;Baggage&gt; во время работы — один класс.
 * Внутри класса доступны только методы ограничения (Baggage).
 */
public class Batch<T extends Baggage> {
    private final String title;
    private final List<T> pieces = new ArrayList<>();

    public Batch(String title) {
        this.title = title;
    }

    public void add(T piece) {
        pieces.add(piece);
    }

    public int size() {
        return pieces.size();
    }

    public String getTitle() {
        return title;
    }

    /** Тип известен точно: get() возвращает T, приведение типов не требуется. */
    public T get(int index) {
        return pieces.get(index);
    }

    /** Сколько мест партии порождает сбор за сверхнорматив (excessFee > 0). */
    public int countFeeCharged(BaggageNorm norm) {
        int count = 0;
        for (T piece : pieces) {
            if (piece.excessFee(norm) > 0.0) {
                count++;
            }
        }
        return count;
    }

    /** Отдать все места и остаться пустым. */
    public List<T> releaseAll() {
        List<T> released = new ArrayList<>(pieces);
        pieces.clear();
        return released;
    }

    /**
     * Обобщённый метод: свой параметр U помимо параметра класса T.
     * Ограничение U extends T: из партии обычных мест нельзя забрать общую —
     * компилятор отклонит вызов ещё до запуска.
     */
    public <U extends T> void takeAll(Batch<U> other) {
        int taken = other.size();
        pieces.addAll(other.releaseAll());
        System.out.println("[Партия] \"" + title + "\": приняты " + taken + " мест из партии \"" + other.getTitle()
                + "\", теперь мест: " + pieces.size());
    }
}
