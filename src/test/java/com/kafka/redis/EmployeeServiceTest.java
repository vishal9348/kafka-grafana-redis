package com.kafka.redis;

import com.kafka.redis.dto.EmployeeRequest;
import com.kafka.redis.entity.Employee;
import com.kafka.redis.repo.EmployeeRepository;
import com.kafka.redis.service.EmployeeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

  @Mock
  private EmployeeRepository employeeRepository;

  @InjectMocks
  private EmployeeServiceImpl employeeService;

  private Employee employee;
  private EmployeeRequest employeeRequest;

  @BeforeEach
  void setUp() {

    employeeRequest = EmployeeRequest.builder()
        .name("Vishal Kumar")
        .email("vishal@example.com")
        .department("Engineering")
        .salary(new BigDecimal("85000"))
        .joiningDate(LocalDate.of(2024, 1, 15))
        .build();

    employee = Employee.builder()
        .id(1L)
        .name("Vishal Kumar")
        .email("vishal@example.com")
        .department("Engineering")
        .salary(new BigDecimal("85000"))
        .joiningDate(LocalDate.of(2024, 1, 15))
        .build();
  }

  // 1. CREATE EMPLOYEE
  @Test
  void shouldCreateEmployee() {

    when(employeeRepository.existsByEmail(
        employeeRequest.getEmail()))
        .thenReturn(false);

    when(employeeRepository.save(any(Employee.class)))
        .thenReturn(employee);

    Employee result =
        employeeService.createEmployee(employeeRequest);

    assertNotNull(result);
    assertEquals(1L, result.getId());
    assertEquals("Vishal Kumar", result.getName());
    assertEquals("vishal@example.com", result.getEmail());

    verify(employeeRepository, times(1))
        .existsByEmail(employeeRequest.getEmail());

    verify(employeeRepository, times(1))
        .save(any(Employee.class));
  }

  // 2. CREATE EMPLOYEE WITH DUPLICATE EMAIL
  @Test
  void shouldThrowExceptionWhenEmailAlreadyExists() {

    when(employeeRepository.existsByEmail(
        employeeRequest.getEmail()))
        .thenReturn(true);

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class,
            () -> employeeService.createEmployee(
                employeeRequest
            )
        );

    assertEquals(
        "Employee email already exists",
        exception.getMessage()
    );

    verify(employeeRepository, never())
        .save(any(Employee.class));
  }

  // 3. GET EMPLOYEE BY ID
  @Test
  void shouldGetEmployeeById() {

    when(employeeRepository.findById(1L))
        .thenReturn(Optional.of(employee));

    Employee result =
        employeeService.getEmployeeById(1L);

    assertNotNull(result);
    assertEquals(1L, result.getId());
    assertEquals("Vishal Kumar", result.getName());

    verify(employeeRepository, times(1))
        .findById(1L);
  }

  // 4. GET EMPLOYEE BY ID - NOT FOUND
  @Test
  void shouldThrowExceptionWhenEmployeeNotFound() {

    when(employeeRepository.findById(99L))
        .thenReturn(Optional.empty());

    RuntimeException exception =
        assertThrows(
            RuntimeException.class,
            () -> employeeService.getEmployeeById(99L)
        );

    assertEquals(
        "Employee not found with ID: 99",
        exception.getMessage()
    );

    verify(employeeRepository, times(1))
        .findById(99L);
  }

  // 5. GET ALL EMPLOYEES
  @Test
  void shouldGetAllEmployees() {

    when(employeeRepository.findAll())
        .thenReturn(List.of(employee));

    List<Employee> result =
        employeeService.getAllEmployees();

    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals("Vishal Kumar", result.get(0).getName());

    verify(employeeRepository, times(1))
        .findAll();
  }

  // 6. UPDATE EMPLOYEE
  @Test
  void shouldUpdateEmployee() {

    EmployeeRequest updateRequest =
        EmployeeRequest.builder()
            .name("Vishal Updated")
            .email("vishal@example.com")
            .department("Backend Engineering")
            .salary(new BigDecimal("95000"))
            .joiningDate(LocalDate.of(2024, 1, 15))
            .build();

    Employee updatedEmployee = Employee.builder()
        .id(1L)
        .name("Vishal Updated")
        .email("vishal@example.com")
        .department("Backend Engineering")
        .salary(new BigDecimal("95000"))
        .joiningDate(LocalDate.of(2024, 1, 15))
        .build();

    when(employeeRepository.findById(1L))
        .thenReturn(Optional.of(employee));

    when(employeeRepository.save(any(Employee.class)))
        .thenReturn(updatedEmployee);

    Employee result =
        employeeService.updateEmployee(1L, updateRequest);

    assertNotNull(result);
    assertEquals("Vishal Updated", result.getName());
    assertEquals(
        "Backend Engineering",
        result.getDepartment()
    );
    assertEquals(
        new BigDecimal("95000"),
        result.getSalary()
    );

    verify(employeeRepository, times(1))
        .findById(1L);

    verify(employeeRepository, times(1))
        .save(any(Employee.class));
  }

  // 7. UPDATE EMPLOYEE - NOT FOUND
  @Test
  void shouldThrowExceptionWhenUpdatingNonExistingEmployee() {

    when(employeeRepository.findById(99L))
        .thenReturn(Optional.empty());

    RuntimeException exception =
        assertThrows(
            RuntimeException.class,
            () -> employeeService.updateEmployee(
                99L,
                employeeRequest
            )
        );

    assertEquals(
        "Employee not found with ID: 99",
        exception.getMessage()
    );

    verify(employeeRepository, never())
        .save(any(Employee.class));
  }

  // 8. DELETE EMPLOYEE
  @Test
  void shouldDeleteEmployee() {

    when(employeeRepository.findById(1L))
        .thenReturn(Optional.of(employee));

    employeeService.deleteEmployee(1L);

    verify(employeeRepository, times(1))
        .findById(1L);

    verify(employeeRepository, times(1))
        .delete(employee);
  }

  // 9. DELETE EMPLOYEE - NOT FOUND
  @Test
  void shouldThrowExceptionWhenDeletingNonExistingEmployee() {

    when(employeeRepository.findById(99L))
        .thenReturn(Optional.empty());

    RuntimeException exception =
        assertThrows(
            RuntimeException.class,
            () -> employeeService.deleteEmployee(99L)
        );

    assertEquals(
        "Employee not found with ID: 99",
        exception.getMessage()
    );

    verify(employeeRepository, never())
        .delete(any(Employee.class));
  }


  @Test
  void shouldThrowExceptionWhenUpdatingWithExistingEmail() {

    EmployeeRequest updateRequest = EmployeeRequest.builder()
        .name("Vishal Updated")
        .email("another@example.com")
        .department("Engineering")
        .salary(new BigDecimal("95000"))
        .joiningDate(LocalDate.of(2024, 1, 15))
        .build();

    when(employeeRepository.findById(1L))
        .thenReturn(Optional.of(employee));

    when(employeeRepository.existsByEmail("another@example.com"))
        .thenReturn(true);

    assertThrows(
        IllegalArgumentException.class,
        () -> employeeService.updateEmployee(1L, updateRequest)
    );

    verify(employeeRepository, never())
        .save(any(Employee.class));
  }

}

