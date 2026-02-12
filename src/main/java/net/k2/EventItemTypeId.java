package net.k2;

import java.util.Arrays;
import java.util.List;

public interface EventItemTypeId {
    int ZERO = 0;

    List<Integer> ONE_TOPUP_EVENT_TYPE_IDS = Arrays.asList(1023, 1024, 1025, 1026, 1027, 1028, 1029, 1030, 2010);
    List<Integer> ONE_TOPUP_GOLDS = Arrays.asList(100, 250, 500, 1_000, 2_000, 3_000, 5_000, 7_000, 10_000);

    int USER_LEVEL_UP = 1022;
    int USER_VIP_EXP = 1033;
    int USER_VIP = 1200;

    int USER_LOGIN_DAY = 7777;
    int FIRST_TOPUP_DAY = 7779;

    int ITEM_47 = 47;       // Special item: received instantly, excluded from mail, exists by event
    int ITEM_2073 = 2073;   // ditto
}
