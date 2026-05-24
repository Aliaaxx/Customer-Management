package com.orderking.desktop.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class CustomerValidator {

    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z\\s'.-]{1,99}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9][\\d\\s\\-().]{6,19}$");

    private CustomerValidator() {
    }

    public static List<String> validate(String name, String email, String phone) {
        List<String> errors = new ArrayList<>();

        String trimmedName = name != null ? name.trim() : "";
        if (trimmedName.isEmpty()) {
            errors.add("Name is required.");
        } else if (trimmedName.length() < 2 || trimmedName.length() > 100) {
            errors.add("Name must be between 2 and 100 characters.");
        } else if (!NAME.matcher(trimmedName).matches()) {
            errors.add("Name can only contain letters, spaces, hyphens, apostrophes, and periods.");
        }

        String trimmedEmail = email != null ? email.trim() : "";
        if (trimmedEmail.isEmpty()) {
            errors.add("Email is required.");
        } else if (trimmedEmail.length() > 100) {
            errors.add("Email must not exceed 100 characters.");
        } else if (!EMAIL.matcher(trimmedEmail).matches()) {
            errors.add("Email must be a valid address.");
        }

        String trimmedPhone = phone != null ? phone.trim() : "";
        if (!trimmedPhone.isEmpty()) {
            if (trimmedPhone.length() > 50) {
                errors.add("Phone must not exceed 50 characters.");
            } else if (!PHONE.matcher(trimmedPhone).matches()) {
                errors.add("Phone must be 7-20 digits (optional +, spaces, dashes, or parentheses).");
            }
        }

        return errors;
    }
}
