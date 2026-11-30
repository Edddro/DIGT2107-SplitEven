package ca.spliteven.digt2107spliteven.service;

public enum SplitMethod {
    EQUAL("Equally"),
    AMOUNT("By amount"),
    PERCENTAGE("By percentage");

    private final String label;

    SplitMethod(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
