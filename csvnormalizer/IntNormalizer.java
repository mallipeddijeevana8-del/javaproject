package csvnormalizer;

class IntNormalizer implements Normalizer {
    public String normalize(String raw) {
        if (raw == null || raw.isBlank()) return raw;
        try {
            return String.valueOf(Integer.parseInt(raw.trim()));
        } catch (Exception e) {
            throw new TypeConversionException("INT");
        }
    }
}