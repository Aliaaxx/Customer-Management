package com.orderking.customermanagement.dto;

public record CustomerFilter(String search, String name, String email, String phone) {

    public static CustomerFilter of(String search, String name, String email, String phone) {
        return new CustomerFilter(
                blankToNull(search),
                blankToNull(name),
                blankToNull(email),
                blankToNull(phone));
    }

    public boolean isEmpty() {
        return search == null && name == null && email == null && phone == null;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
