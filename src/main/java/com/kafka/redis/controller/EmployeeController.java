package com.kafka.redis.controller;

import com.kafka.redis.dto.EmployeeRequest;
import com.kafka.redis.entity.Employee;
import com.kafka.redis.service.EmployeeService;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

  private final EmployeeService employeeService;

  // Create Employee
  @PostMapping
  public ResponseEntity<Employee> createEmployee(@RequestBody EmployeeRequest request) {

    return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.createEmployee(request));
  }

  // Get Employee By ID
  @GetMapping("/{id}")
  public ResponseEntity<Employee> getEmployeeById(@PathVariable Long id) {

    return ResponseEntity.ok(employeeService.getEmployeeById(id));
  }

  // Get All Employees
  @GetMapping
  public ResponseEntity<List<Employee>> getAllEmployees() {

    return ResponseEntity.ok(employeeService.getAllEmployees());
  }

  // Update Employee
  @PutMapping("/{id}")
  public ResponseEntity<Employee> updateEmployee(@PathVariable Long id, @RequestBody EmployeeRequest request) {

    return ResponseEntity.ok(employeeService.updateEmployee(id, request));
  }

  // Delete Employee
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {

    employeeService.deleteEmployee(id);

    return ResponseEntity.noContent().build();
  }
}

