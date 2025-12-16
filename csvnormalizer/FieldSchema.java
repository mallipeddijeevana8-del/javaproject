package csvnormalizer;

class FieldSchema {
    String name;
    String type; // string, int, date
    boolean required;
    String regex;
    Double min;
    Double max;
}