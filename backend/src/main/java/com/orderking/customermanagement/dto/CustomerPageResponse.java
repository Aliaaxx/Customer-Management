package com.orderking.customermanagement.dto;

import com.orderking.customermanagement.entity.Customer;
import org.springframework.data.domain.Page;

import java.util.List;

public record CustomerPageResponse(
        List<Customer> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static CustomerPageResponse from(Page<Customer> page) {
        return new CustomerPageResponse(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
