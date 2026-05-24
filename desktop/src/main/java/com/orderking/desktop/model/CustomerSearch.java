package com.orderking.desktop.model;

public class CustomerSearch {

    private final String search;
    private final String name;
    private final String email;
    private final String phone;

    private CustomerSearch(String search, String name, String email, String phone) {
        this.search = search;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public static CustomerSearch empty() {
        return new CustomerSearch(null, null, null, null);
    }

    public static CustomerSearch allFields(String query) {
        if (query == null || query.isBlank()) {
            return empty();
        }
        return new CustomerSearch(query.trim(), null, null, null);
    }

    public static CustomerSearch byField(String field, String query) {
        if (query == null || query.isBlank()) {
            return empty();
        }
        String value = query.trim();
        if ("name".equals(field)) {
            return new CustomerSearch(null, value, null, null);
        }
        if ("email".equals(field)) {
            return new CustomerSearch(null, null, value, null);
        }
        if ("phone".equals(field)) {
            return new CustomerSearch(null, null, null, value);
        }
        return allFields(value);
    }

    public String getSearch() {
        return search;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isEmpty() {
        return search == null && name == null && email == null && phone == null;
    }
}
