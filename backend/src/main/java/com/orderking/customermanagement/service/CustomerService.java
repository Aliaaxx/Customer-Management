package com.orderking.customermanagement.service;

import com.orderking.customermanagement.dto.CustomerFilter;
import com.orderking.customermanagement.entity.Customer;
import com.orderking.customermanagement.exception.DuplicateCustomerException;
import com.orderking.customermanagement.exception.ResourceNotFoundException;
import com.orderking.customermanagement.repository.CustomerRepository;
import com.orderking.customermanagement.repository.CustomerSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public Page<Customer> findAll(Pageable pageable, CustomerFilter filter) {
        Specification<Customer> spec = CustomerSpecifications.withFilter(filter);
        return customerRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    @Transactional
    public Customer create(Customer customer) {
        customer.setId(null);
        normalize(customer);
        validateUnique(customer, null);
        return customerRepository.save(customer);
    }

    @Transactional
    public Customer update(Long id, Customer updated) {
        Customer existing = findById(id);
        existing.setName(updated.getName());
        existing.setEmail(updated.getEmail());
        existing.setPhone(updated.getPhone());
        normalize(existing);
        validateUnique(existing, id);
        return customerRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!customerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Customer not found with id: " + id);
        }
        customerRepository.deleteById(id);
    }

    private void normalize(Customer customer) {
        customer.setEmail(customer.getEmail().trim().toLowerCase());
        String phone = customer.getPhone();
        if (phone == null || phone.isBlank()) {
            customer.setPhone(null);
        } else {
            customer.setPhone(phone.trim());
        }
    }

    private void validateUnique(Customer customer, Long excludeId) {
        Map<String, String> errors = new LinkedHashMap<>();

        String email = customer.getEmail();
        boolean emailTaken = excludeId == null
                ? customerRepository.existsByEmail(email)
                : customerRepository.existsByEmailAndIdNot(email, excludeId);
        if (emailTaken) {
            errors.put("email", "Email is already in use.");
        }

        String phone = customer.getPhone();
        if (phone != null) {
            boolean phoneTaken = excludeId == null
                    ? customerRepository.existsByPhone(phone)
                    : customerRepository.existsByPhoneAndIdNot(phone, excludeId);
            if (phoneTaken) {
                errors.put("phone", "Phone number is already in use.");
            }
        }

        if (!errors.isEmpty()) {
            throw new DuplicateCustomerException(errors);
        }
    }
}
