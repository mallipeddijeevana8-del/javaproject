package csvnormalizer;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

class Schema {
    List<FieldSchema> fields = new ArrayList<>();

    static Schema load(Path jsonPath) throws IOException {
        String json = Files.readString(jsonPath);
        Schema schema = new Schema();

        Pattern p = Pattern.compile("\\{(.*?)\\}", Pattern.DOTALL);
        Matcher m = p.matcher(json);

        while (m.find()) {
            String block = m.group(1);
            FieldSchema fs = new FieldSchema();

            fs.name = extract(block, "name");
            fs.type = extract(block, "type");
            fs.required = Boolean.parseBoolean(extract(block, "required"));
            fs.regex = extract(block, "regex");

            String min = extract(block, "min");
            String max = extract(block, "max");

            fs.min = min == null ? null : Double.parseDouble(min);
            fs.max = max == null ? null : Double.parseDouble(max);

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
