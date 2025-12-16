package csvnormalizer;

import java.io.*;
import java.nio.file.*;
import java.util.*;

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
