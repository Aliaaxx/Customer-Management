package com.orderking.customermanagement.repository;

import com.orderking.customermanagement.dto.CustomerFilter;
import com.orderking.customermanagement.entity.Customer;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;

public final class CustomerSpecifications {

    private CustomerSpecifications() {
    }

    public static Specification<Customer> withFilter(CustomerFilter filter) {
        return (root, query, criteriaBuilder) -> {
            if (filter == null || filter.isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            List<Predicate> predicates = new ArrayList<>();

            if (filter.search() != null) {
                String pattern = likePattern(filter.search());
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("phone")), pattern)
                ));
            }
            if (filter.name() != null) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("name")), likePattern(filter.name())));
            }
            if (filter.email() != null) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("email")), likePattern(filter.email())));
            }
            if (filter.phone() != null) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("phone")), likePattern(filter.phone())));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String likePattern(String value) {
        return "%" + value.toLowerCase() + "%";
    }
}
