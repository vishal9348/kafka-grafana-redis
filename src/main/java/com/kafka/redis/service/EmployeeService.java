package com.kafka.redis.service;

import com.kafka.redis.dto.EmployeeRequest;
import com.kafka.redis.entity.Employee;

import java.util.List;

public interface EmployeeService {

  Employee createEmployee(EmployeeRequest request);

  Employee getEmployeeById(Long id);

  List<Employee> getAllEmployees();

  Employee updateEmployee(Long id, EmployeeRequest request);

  void deleteEmployee(Long id);
}

