package csvnormalizer;

class NormalizerFactory {
    static Normalizer of(String type) {
        return switch (type) {
            case "int" -> new IntNormalizer();
            case "date" -> new DateNormalizer();
            default -> new StringNormalizer();
        };
    }
}