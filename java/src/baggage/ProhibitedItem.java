package baggage;

/**
 * Предмет, запрещённый к провозу в зарегистрированном багаже.
 *
 * Категория разрешения (Resolution) определяет дальнейшую судьбу места багажа
 * по сценарию 3: устранимый предмет пассажир убирает и место проходит повторный
 * досмотр (шаг 5а); опасный груз изымается до разбирательства (шаг 5в);
 * предмет, запрещённый к обороту, влечёт вызов полиции и изъятие как
 * вещественное доказательство (шаг 5г, правило 14).
 */
public enum ProhibitedItem {
    POWERBANK("литий-ионный powerbank", Resolution.REMOVABLE),
    GAS_CANISTER("газовый баллон от туристической горелки", Resolution.DANGEROUS),
    FIREARM("огнестрельное оружие", Resolution.CONTRABAND),
    NARCOTICS("наркотические вещества", Resolution.CONTRABAND);

    /** Что система делает с местом багажа после обнаружения предмета. */
    public enum Resolution {
        REMOVABLE("предмет устранимый: пассажир убирает его, место проходит повторный досмотр"),
        DANGEROUS("опасный груз: место изымается до разбирательства"),
        CONTRABAND("предмет запрещён к обороту: полиция, протокол, изъятие как вещественное доказательство");

        private final String description;

        Resolution(String description) {
            this.description = description;
        }

        public String description() {
            return description;
        }
    }

    private final String label;
    private final Resolution resolution;

    ProhibitedItem(String label, Resolution resolution) {
        this.label = label;
        this.resolution = resolution;
    }

    public String label() {
        return label;
    }

    public Resolution getResolution() {
        return resolution;
    }
}
