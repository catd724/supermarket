package com.supermarket.erp.utils;

import java.util.regex.Pattern;

public class ValidationUtils {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{3}-\\d{3,4}-\\d{4}$|^\\d{7,15}$");
    private static final Pattern SKU_PATTERN = Pattern.compile("^[A-Z0-9-]{3,50}$");

    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) return true; // Nullable in DB
        return EMAIL_PATTERN.matcher(email).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) return false;
        return PHONE_PATTERN.matcher(phone).matches();
    }

    public static boolean isValidSku(String sku) {
        if (sku == null || sku.trim().isEmpty()) return false;
        return SKU_PATTERN.matcher(sku.toUpperCase()).matches();
    }

    public static boolean isPositive(double val) {
        return val >= 0.0;
    }

    public static boolean isStrictlyPositive(int val) {
        return val > 0;
    }
}
