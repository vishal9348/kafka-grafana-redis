package com.kafka.redis.service;

import com.kafka.redis.dto.EmployeeRequest;
import com.kafka.redis.entity.Employee;
import com.kafka.redis.repo.EmployeeRepository;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.CacheEvict;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class EmployeeServiceImpl implements EmployeeService {

  private final EmployeeRepository employeeRepository;

  @Override
  @CachePut(value = "employees", key = "#result.id")
  public Employee createEmployee(EmployeeRequest request) {

    if (employeeRepository.existsByEmail(request.getEmail())) {
      throw new IllegalArgumentException("Employee email already exists");
    }

    Employee employee = Employee.builder()
        .name(request.getName())
        .email(request.getEmail())
        .department(request.getDepartment())
        .salary(request.getSalary())
        .joiningDate(request.getJoiningDate())
        .build();

    return employeeRepository.save(employee);
  }

  @Override
  @Transactional(readOnly = true)
  @Cacheable(value = "employees", key = "#id")
  public Employee getEmployeeById(Long id) {

    System.out.println("Fetching employee from MYSQL: " + id);
    return employeeRepository.findById(id).orElseThrow(() ->
        new RuntimeException("Employee not found with ID: " + id));
  }

  @Override
  @Transactional(readOnly = true)
  public List<Employee> getAllEmployees() {

    return employeeRepository.findAll();
  }

  @Override
  @CachePut(value = "employees", key = "#id")
  public Employee updateEmployee(Long id, EmployeeRequest request) {

    Employee employee = employeeRepository.findById(id).orElseThrow(() ->
        new RuntimeException("Employee not found with ID: " + id));

    if (!employee.getEmail().equals(request.getEmail())
        && employeeRepository.existsByEmail(request.getEmail())) {

      throw new IllegalArgumentException(
          "Employee email already exists"
      );
    }

    employee.setName(request.getName());
    employee.setEmail(request.getEmail());
    employee.setDepartment(request.getDepartment());
    employee.setSalary(request.getSalary());
    employee.setJoiningDate(request.getJoiningDate());

    return employeeRepository.save(employee);
  }

  @Override
  @CacheEvict(value = "employees", key = "#id")
  public void deleteEmployee(Long id) {

    Employee employee = employeeRepository.findById(id).orElseThrow(() ->
        new RuntimeException("Employee not found with ID: " + id));

    employeeRepository.delete(employee);
  }
}

