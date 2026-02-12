package net.k2;

public enum Status {

    SUCCESS(0),
    ERROR(1),
    TOO_MANY(2),
    BLOCK(3),
    NO_MAIL(4),
    MIP(5);

    private final int value;

    Status(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    @Override
    public String toString() {
        return String.valueOf(this.value);
    }
}
