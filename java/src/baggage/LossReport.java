package baggage;

/**
 * Акт о розыске: документ, оформляемый при задержке, утрате или повреждении
 * места багажа (сценарии 4-5). Относится ровно к одному месту багажа,
 * оформляется сотрудником, связан с уведомлением пассажира.
 *
 * Правило 11: у места багажа одновременно не может быть более одного открытого
 * акта (проверка в BaggageOffice.openReport); акт закрывается только после
 * фактической выдачи или доставки места пассажиру.
 */
public class LossReport {
    /** Вид акта: задержка (сценарий 4), утрата, повреждение (сценарий 5). */
    public enum Kind {
        DELAY("задержка места багажа"),
        LOST("утеря места багажа"),
        DAMAGE("повреждение места багажа");

        private final String description;

        Kind(String description) {
            this.description = description;
        }

        public String description() {
            return description;
        }
    }

    private final String number;
    private final Baggage piece;
    private final Kind kind;
    private final String reason;
    private boolean open;

    public LossReport(String number, Baggage piece, Kind kind, String reason) {
        this.number = number;
        this.piece = piece;
        this.kind = kind;
        this.reason = reason;
        this.open = true;
    }

    public String getNumber() {
        return number;
    }

    public Baggage getPiece() {
        return piece;
    }

    public Kind getKind() {
        return kind;
    }

    public String getReason() {
        return reason;
    }

    public boolean isOpen() {
        return open;
    }

    /** Закрытие акта с формулировкой решения (правило 11). */
    public void close(String resolution) {
        if (!open) {
            System.out.println("[Розыск] Акт " + number + " уже закрыт");
            return;
        }

        open = false;
        System.out.println("[Розыск] Акт " + number + " (" + kind.description() + ") закрыт: " + resolution
                + " (правило 11)");
    }

    @Override
    public String toString() {
        return "Акт " + number + " [" + kind.description() + "]: место багажа " + piece.getTagNumber()
                + (open ? ", ОТКРЫТ" : ", закрыт") + " — " + reason;
    }
}
