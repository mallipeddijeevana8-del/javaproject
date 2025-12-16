package csvnormalizer;

import java.util.*;

abstract class ValidationRule {
    ValidationRule next;

    ValidationRule linkWith(ValidationRule next) {
        this.next = next;
        return next;
    }

    final Optional<String> check(String value, FieldSchema fs) {
        Optional<String> err = validate(value, fs);
        if (err.isPresent()) return err;
        return next == null ? Optional.empty() : next.check(value, fs);
    }

    protected abstract Optional<String> validate(String value, FieldSchema fs);
}