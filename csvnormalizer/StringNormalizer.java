package csvnormalizer;

class StringNormalizer implements Normalizer {
    public String normalize(String raw) {
        return raw == null ? "" : raw.trim();
    }
}