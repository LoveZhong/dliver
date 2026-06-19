package com.express.utils;

import java.util.concurrent.ThreadLocalRandom;

public class PickupCodeUtil {

    public static String generate() {
        return String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }

    public static boolean validate(String code) {
        return code != null && code.matches("\\d{6}");
    }
}