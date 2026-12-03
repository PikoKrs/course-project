package baggage;

/** Списание сбора (например, сотруднику авиакомпании): суммы в кассу не приносит. */
public record Waiver(String reason) implements FeePayment {
}
