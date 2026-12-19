package baggage;

public final class FragileBaggage extends Baggage {

    public FragileBaggage(String tagNumber, String issueDate, double weightKg, double dimsSumCm) {
        super(tagNumber, issueDate, weightKg, dimsSumCm);
        System.out.println("[Хрупкое] Оформлено хрупкое место багажа (акты о повреждении фиксируются по сценарию 5)");
    }

    @Override
    public void markDamaged() {
        super.markDamaged();
        System.out.println("[Хрупкое] К месту багажа " + getTagNumber() + " добавлена пометка \"повреждено\"");
    }

    @Override
    public double excessFee(BaggageNorm norm) {
        return 0.0;
    }

    @Override
    public String describe() {
        if (isDamaged()) {
            return "Хрупкое место багажа " + getTagNumber() + ": вес " + weightKg
                    + " кг, статус: выдано с пометкой \"повреждено\" (сценарий 5)";
        }

        return "Хрупкое место багажа " + getTagNumber() + ": вес " + weightKg + " кг, повреждений нет";
    }
}
