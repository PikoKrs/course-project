package baggage;

/** Оплата наличными: сумма сбора. record создаёт equals/hashCode/toString сам. */
public record Cash(Rubles amount) implements FeePayment {
}
