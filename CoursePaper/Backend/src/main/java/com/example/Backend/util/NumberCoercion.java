package com.example.Backend.util;

/** Avoids nullable unboxing warnings when mapping DTO numbers to primitives. */
public final class NumberCoercion {

    private NumberCoercion() {}

    public static double toDouble(Double value, double defaultValue) {
        return value != null ? value : defaultValue;
    }

    public static int toInt(Integer value, int defaultValue) {
        return value != null ? value : defaultValue;
    }
}
