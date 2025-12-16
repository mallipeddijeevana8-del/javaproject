package csvnormalizer;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.regex.*;

/* =========================
   Exceptions
   ========================= */
class SchemaMismatchException extends RuntimeException {
    SchemaMismatchException(String msg) { super(msg); }
}

class TypeConversionException extends RuntimeException {
    TypeConversionException(String msg) { super(msg); }
} 

/* =========================
   Schema Model
   ========================= */
class FieldSchema {
    String name;
    String type; // string,int,date
    boolean required;
    String regex;
    Double min;
    Double max;
}

class Schema {
    List<FieldSchema> fields = new ArrayList<>();

    // SIMPLE JSON PARSER (exam/demo safe)
    static Schema load(Path jsonPath) throws IOException {
        String json = Files.readString(jsonPath);
        Schema schema = new Schema();

        Pattern fieldPattern = Pattern.compile(
                "\\{(.*?)\\}", Pattern.DOTALL);
        Matcher matcher = fieldPattern.matcher(json);

        while (matcher.find()) {
            String block = matcher.group(1);
            FieldSchema fs = new FieldSchema();

            fs.name = extract(block, "name");
            fs.type = extract(block, "type");
            fs.required = Boolean.parseBoolean(extract(block, "required"));
            fs.regex = extract(block, "regex");
            fs.min = extract(block, "min") == null ? null :
                    Double.parseDouble(extract(block, "min"));
            fs.max = extract(block, "max") == null ? null :
                    Double.parseDouble(extract(block, "max"));

            schema.fields.add(fs);
        }

        if (schema.fields.isEmpty())
            throw new SchemaMismatchException("Invalid schema");

        return schema;
    }

    static String extract(String src, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*\"?(.*?)\"?(,|$)");
        Matcher m = p.matcher(src);
        return m.find() ? m.group(1).trim() : null;
    }
}

/* =========================
   Validation Rules
   ========================= */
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

class RequiredRule extends ValidationRule {
    protected Optional<String> validate(String value, FieldSchema fs) {
        if (fs.required && (value == null || value.isBlank()))
            return Optional.of("REQUIRED");
        return Optional.empty();
    }
}

class RegexRule extends ValidationRule {
    protected Optional<String> validate(String value, FieldSchema fs) {
        if (fs.regex != null && value != null && !value.isBlank()) {
            if (!Pattern.matches(fs.regex, value))
                return Optional.of("REGEX");
        }
        return Optional.empty();
    }
}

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

/* =========================
   Rule Factory
   ========================= */
class RuleFactory {
    static ValidationRule build(FieldSchema fs) {
        ValidationRule head = new RequiredRule();
        ValidationRule cur = head;

        if (fs.regex != null) cur = cur.linkWith(new RegexRule());
        if (fs.min != null || fs.max != null)
            cur.linkWith(new RangeRule());

        return head;
    }
}

/* =========================
   Normalizers
   ========================= */
interface Normalizer {
    String normalize(String raw);
}

class StringNormalizer implements Normalizer {
    public String normalize(String raw) {
        return raw == null ? "" : raw.trim();
    }
}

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

class NormalizerFactory {
    static Normalizer of(String type) {
        return switch (type) {
            case "int" -> new IntNormalizer();
            case "date" -> new DateNormalizer();
            default -> new StringNormalizer();
        };
    }
}

/* =========================
   Stats Builder
   ========================= */
class StatsBuilder {
    long total, accepted, rejected;
    Map<String, Long> ruleCount = new HashMap<>();

    void incRule(String rule) {
        ruleCount.merge(rule, 1L, Long::sum);
    }

    List<String> build() {
        List<String> out = new ArrayList<>();
        out.add("total," + total);
        out.add("accepted," + accepted);
        out.add("rejected," + rejected);
        out.add("rejection_rate,%"
                + (rejected * 100.0 / Math.max(1, total)));
        ruleCount.forEach((k, v) -> out.add(k + "," + v));
        return out;
    }
}

/* =========================
   CSV Validator
   ========================= */
class CSVValidator {
    Schema schema;
    StatsBuilder stats = new StatsBuilder();

    CSVValidator(Schema schema) {
        this.schema = schema;
    }

    void validate(Path csv) throws IOException {

        try (BufferedReader br = Files.newBufferedReader(csv);
             BufferedWriter clean = Files.newBufferedWriter(Paths.get("clean.csv"));
             BufferedWriter reject = Files.newBufferedWriter(Paths.get("rejects.csv"));
             BufferedWriter audit = Files.newBufferedWriter(Paths.get("audit.txt"))) {

            String header = br.readLine();
            clean.write(header + "\n");
            reject.write(header + ",reason\n");

            String row;
            while ((row = br.readLine()) != null) {
                stats.total++;
                String[] cells = row.split(",", -1);

                boolean ok = true;
                List<String> reasons = new ArrayList<>();

                for (int i = 0; i < schema.fields.size(); i++) {
                    FieldSchema fs = schema.fields.get(i);
                    String raw = i < cells.length ? cells[i] : "";

                    try {
                        String norm = NormalizerFactory.of(fs.type).normalize(raw);
                        cells[i] = norm;

                        ValidationRule rule = RuleFactory.build(fs);
                        Optional<String> err = rule.check(norm, fs);
                        if (err.isPresent()) {
                            ok = false;
                            reasons.add(fs.name + ":" + err.get());
                            stats.incRule(err.get());
                        }
                    } catch (TypeConversionException e) {
                        ok = false;
                        reasons.add(fs.name + ":" + e.getMessage());
                        stats.incRule(e.getMessage());
                    }
                }

                if (ok) {
                    stats.accepted++;
                    clean.write(String.join(",", cells) + "\n");
                } else {
                    stats.rejected++;
                    reject.write(row + "," + String.join("|", reasons) + "\n");
                    audit.write("Row " + stats.total + " -> " + reasons + "\n");
                }
            }
        }

        Files.write(Paths.get("stats.csv"), stats.build());
    }
}

/* =========================
   MAIN CLASS
   ========================= */
public class Project {
    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.out.println("Usage: validate raw.csv schema.json");
            return;
        }

        if ("validate".equals(args[0])) {
            Path csv = Paths.get(args[1]);
            Path schemaFile = Paths.get(args[2]);

            Schema schema = Schema.load(schemaFile);
            new CSVValidator(schema).validate(csv);

            System.out.println("Validation complete ✔");
        }
    }
}