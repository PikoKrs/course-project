package baggage;

/**
 * ЛР7 ч.2. Обработка варианта оплаты — аналог std::visit из ч. 1.
 *
 * Паттерн switch по типам (case Cash cash -> ...) появился только в Java 21,
 * поэтому на JDK 17 обработка выполняется цепочкой instanceof с привязкой
 * переменной: каждая ветка получает значение своего типа без явного приведения.
 * Если в switch/instanceof-цепочке забыть один из вариантов, компилятор
 * не проверит полноту — этого не пропустить помогает только дисциплина
 * (в ч. 1 std::visit не компилировался без полного набора лямбд).
 */
public final class FeePaymentOps {

    private FeePaymentOps() {
    }

    /** Описание способа оплаты: какая ветка instanceof — такой и текст. */
    public static String describe(FeePayment payment) {
        if (payment instanceof Cash cash) {
            return "оплата наличными: " + cash.amount();
        }
        if (payment instanceof Card card) {
            return "оплата картой *" + card.lastDigits() + ": " + card.amount();
        }
        if (payment instanceof Waiver waiver) {
            return "сбор списан: " + waiver.reason();
        }
        throw new IllegalArgumentException("неизвестный способ оплаты: " + payment);
    }

    /** Сумма, поступившая в кассу: списание кассу не пополняет. */
    public static Rubles amount(FeePayment payment) {
        if (payment instanceof Cash cash) {
            return cash.amount();
        }
        if (payment instanceof Card card) {
            return card.amount();
        }
        return Rubles.ofRubles(0);
    }
}
