package baggage;

import java.util.function.BiFunction;

/**
 * ЛР7 ч.2. Правило расчёта сбора — поле-делегат BiFunction<Baggage, BaggageNorm, Rubles>
 * (аналог std::function в поле из ч. 1). Правило задаётся лямбдой прямо в конструкторе
 * и заменяется другой лямбдой через setRule — без нового класса на каждое правило.
 * В ЛР5 роль правила играл интерфейс FeePolicy с классом на каждое правило.
 */
public class FeeCalculator {

    private BiFunction<Baggage, BaggageNorm, Rubles> rule;

    public FeeCalculator(BiFunction<Baggage, BaggageNorm, Rubles> rule) {
        this.rule = rule;
    }

    /** Смена поведения: просто ещё одна лямбда. */
    public void setRule(BiFunction<Baggage, BaggageNorm, Rubles> rule) {
        this.rule = rule;
    }

    /** Вызов сохранённого правила: apply() у функционального интерфейса. */
    public Rubles feeFor(Baggage piece, BaggageNorm norm) {
        return rule.apply(piece, norm);
    }
}
