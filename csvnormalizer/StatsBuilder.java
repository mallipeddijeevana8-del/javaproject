package csvnormalizer;

import java.util.*;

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

