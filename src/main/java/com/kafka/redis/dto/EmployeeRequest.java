package com.kafka.redis.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeRequest {

  private String name;

  private String email;

  private String department;

  private BigDecimal salary;

  private LocalDate joiningDate;
}

