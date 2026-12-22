package baggage;

/** Оплата банковской картой: сумма сбора и последние цифры номера карты. */
public record Card(Rubles amount, String lastDigits) implements FeePayment {
}
