package csvnormalizer;

class SchemaMismatchException extends RuntimeException {
    SchemaMismatchException(String msg) {
        super(msg);
    }
}

