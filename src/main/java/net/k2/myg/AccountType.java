package net.k2.myg;

public enum AccountType {

    FACEBOOK(1),
    INSTANT_PLAY(6);

    private final int value;

    AccountType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

}
