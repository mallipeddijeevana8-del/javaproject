package csvnormalizer;

import java.time.*;
import java.time.format.*;

class DateNormalizer implements Normalizer {
    DateTimeFormatter in = DateTimeFormatter.ofPattern("d-M-uuuu");

    public String normalize(String raw) {
        if (raw == null || raw.isBlank()) return raw;
        try {
            LocalDate d = LocalDate.parse(raw.trim(), in);
            return d.toString();
        } catch (Exception e) {
            throw new TypeConversionException("DATE");
        }
    }
}