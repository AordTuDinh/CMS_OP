package net.k2;

public enum TopupType {
    // Gosu
    GOSU_GOLD(1),
    IAP_GOLD(2),
    GOSU_PACK(3),
    IAP_PACK(4),
    GOSU_MONCARD(5),
    IAP_MONCARD(6),
    // Else
    UNDEFINED(0),
    SMS(1),
    CARD(2),
    IAP_IOS(30),
    IAP_ANDROID(40),
    IBANKING(5),
    BIT_XU(6),
    ZING_XU(7),
    SCOIN(8),
    MONTHLY_CARD(101),
    MONTHLY_IAP(102),
    EVENT(1000);


    private final int value;

    TopupType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    @Override
    public String toString() {
        return String.valueOf(this.value);
    }

    public static TopupType byValue(int value) {
        for (TopupType type : TopupType.values()) {
            if (type.value == value) {
                return type;
            }
        }
        return null;
    }
}
