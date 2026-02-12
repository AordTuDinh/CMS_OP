package net.k2;

import java.util.List;
import java.util.Random;
import java.util.UUID;

public class RandomUtil {

    private static final Random random = new Random();

    public static int randomInt(int min, int max) {
        return random.nextInt(max - min + 1) + min;
    }

    public static String genSessionId() {
        return UUID.randomUUID().toString();
    }


    public static String genPassword() {
        return String.valueOf(randomInt(100000, 999999));
    }

    public static void shuffleArray(Object[] ar) {
        for (int i = ar.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Util.swap(ar, i, j);
        }
    }

    public static <T> T chooseOne(List<T> list) {
        return list.get(random.nextInt(list.size()));
    }
}
