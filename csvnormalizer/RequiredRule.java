package csvnormalizer;

import java.util.*;

class RequiredRule extends ValidationRule {
    protected Optional<String> validate(String value, FieldSchema fs) {
        if (fs.required && (value == null || value.isBlank()))
            return Optional.of("REQUIRED");
        return Optional.empty();
    }
}