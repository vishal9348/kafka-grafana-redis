package com.kafka.redis;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.kafka.redis.controller.EmployeeController;
import com.kafka.redis.dto.EmployeeRequest;
import com.kafka.redis.entity.Employee;
import com.kafka.redis.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private EmployeeService employeeService;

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

  // CREATE EMPLOYEE
  @Test
  void shouldCreateEmployee() throws Exception {

    when(employeeService.createEmployee(
        any(EmployeeRequest.class)))
        .thenReturn(employee);

    mockMvc.perform(post("/api/employees")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(
                employeeRequest
            )))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name")
            .value("Vishal Kumar"))
        .andExpect(jsonPath("$.email")
            .value("vishal@example.com"))
        .andExpect(jsonPath("$.department")
            .value("Engineering"));

    verify(employeeService, times(1))
        .createEmployee(any(EmployeeRequest.class));
  }

  // GET EMPLOYEE BY ID
  @Test
  void shouldGetEmployeeById() throws Exception {

    when(employeeService.getEmployeeById(1L))
        .thenReturn(employee);

    mockMvc.perform(get("/api/employees/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name")
            .value("Vishal Kumar"))
        .andExpect(jsonPath("$.email")
            .value("vishal@example.com"));

    verify(employeeService, times(1))
        .getEmployeeById(1L);
  }

  // GET ALL EMPLOYEES
  @Test
  void shouldGetAllEmployees() throws Exception {

    when(employeeService.getAllEmployees())
        .thenReturn(List.of(employee));

    mockMvc.perform(get("/api/employees"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].name")
            .value("Vishal Kumar"));

    verify(employeeService, times(1))
        .getAllEmployees();
  }

  // UPDATE EMPLOYEE
  @Test
  void shouldUpdateEmployee() throws Exception {

    Employee updatedEmployee = Employee.builder()
        .id(1L)
        .name("Vishal Updated")
        .email("vishal@example.com")
        .department("Backend Engineering")
        .salary(new BigDecimal("95000"))
        .joiningDate(LocalDate.of(2024, 1, 15))
        .build();

    EmployeeRequest updateRequest = EmployeeRequest.builder()
        .name("Vishal Updated")
        .email("vishal@example.com")
        .department("Backend Engineering")
        .salary(new BigDecimal("95000"))
        .joiningDate(LocalDate.of(2024, 1, 15))
        .build();

    when(employeeService.updateEmployee(
        eq(1L), any(EmployeeRequest.class)))
        .thenReturn(updatedEmployee);

    mockMvc.perform(put("/api/employees/1")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(
                updateRequest
            )))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name")
            .value("Vishal Updated"))
        .andExpect(jsonPath("$.salary")
            .value(95000));

    verify(employeeService, times(1))
        .updateEmployee(eq(1L), any(EmployeeRequest.class));
  }

  // DELETE EMPLOYEE
  @Test
  void shouldDeleteEmployee() throws Exception {

    doNothing().when(employeeService)
        .deleteEmployee(1L);

    mockMvc.perform(delete("/api/employees/1"))
        .andExpect(status().isNoContent());

    verify(employeeService, times(1))
        .deleteEmployee(1L);
  }
}

