package csvnormalizer;

import java.util.*;
import java.util.regex.*;

class RegexRule extends ValidationRule {
    protected Optional<String> validate(String value, FieldSchema fs) {
        if (fs.regex != null && value != null && !value.isBlank()) {
            if (!Pattern.matches(fs.regex, value))
                return Optional.of("REGEX");
        }
        return Optional.empty();
    }
}