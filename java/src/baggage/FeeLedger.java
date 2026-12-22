package baggage;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * ЛР7 ч.2. Ведомость сборов за сверхнорматив. Справочник «бирка -> сумма» — TreeMap:
 * это аналог std::map из ч. 1 с обходом по порядку ключей (бирки по алфавиту);
 * HashMap дал бы тот же поиск, но без порядка. Лямбды в методах класса видят поле
 * freeAllowanceKg — неявный захват this (аналог явного [this] в ч. 1).
 */
public class FeeLedger {

    private final Map<String, Rubles> entries = new TreeMap<>();
    private double freeAllowanceKg;

    public FeeLedger(double freeAllowanceKg) {
        this.freeAllowanceKg = freeAllowanceKg;
    }

    public void setAllowance(double freeAllowanceKg) {
        this.freeAllowanceKg = freeAllowanceKg;
    }

    /** Нет ключа — merge положит сумму, есть — сложит через Rubles::plus (аналог operator[] с +=). */
    public void recordFee(String tagNumber, Rubles fee) {
        entries.merge(tagNumber, fee, Rubles::plus);
    }

    /** Сколько мест тяжелее льготного лимита: лямбда захватывает this и видит поле объекта. */
    public long countOverweight(List<Baggage> pieces) {
        return pieces.stream().filter(piece -> piece.getWeightKg() > freeAllowanceKg).count();
    }

    public Rubles total() {
        return entries.values().stream().reduce(Rubles.ofRubles(0), Rubles::plus);
    }

    /** Обход справочника: forEach с двумя параметрами — ключ и значение (аналог структурного связывания). */
    public void print() {
        System.out.println("  Ведомость сборов (TreeMap, обход по порядку ключей):");
        entries.forEach((tagNumber, fee) -> System.out.println("    " + tagNumber + ": " + fee));
    }
}
