package csvnormalizer;

import java.util.*;

class RangeRule extends ValidationRule {
    protected Optional<String> validate(String value, FieldSchema fs) {
        if (value == null || value.isBlank()) return Optional.empty();
        try {
            double d = Double.parseDouble(value);
            if (fs.min != null && d < fs.min) return Optional.of("MIN");
            if (fs.max != null && d > fs.max) return Optional.of("MAX");
        } catch (Exception e) {
            return Optional.of("RANGE");
        }
        return Optional.empty();
    }
}
