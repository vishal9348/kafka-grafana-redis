package com.kafka.redis;

import com.kafka.KafkaApplication;
import com.kafka.redis.dto.EmployeeRequest;
import com.kafka.redis.entity.Employee;
import com.kafka.redis.repo.EmployeeRepository;
import com.kafka.redis.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    classes = KafkaApplication.class,
    properties = {
        "spring.datasource.url=jdbc:h2:mem:redis-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",

        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",

        "spring.jpa.show-sql=true",
        "spring.kafka.listener.auto-startup=false",
        "app.cache.employee-ttl=2s"
    })
@EntityScan(basePackages = "com.kafka")
@Testcontainers
class EmployeeRedisIntegrationTest {

  @Container
  static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine"))
      .withExposedPorts(6379);

  @DynamicPropertySource
  static void redisProperties(DynamicPropertyRegistry registry) {

    registry.add("spring.data.redis.host", REDIS::getHost);

    registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
  }

  @Autowired
  private StringRedisTemplate redisTemplate;

  @Autowired
  private RedisConnectionFactory redisConnectionFactory;
  @Autowired
  private EmployeeService employeeService;

  @Autowired
  private EmployeeRepository employeeRepository;

  @Autowired
  private CacheManager cacheManager;

  private Cache employeeCache;

  private Employee employee;

  @BeforeEach
  void setUp() {

    employeeCache = cacheManager.getCache("employees");

    assertNotNull(employeeCache, "Employees cache is not configured");

    employeeCache.clear();

    employeeRepository.deleteAll();

    employee = Employee.builder()
        .name("Vishal Kumar")
        .email("vishal@example.com")
        .department("Engineering")
        .salary(new BigDecimal("85000"))
        .joiningDate(LocalDate.of(2024, 1, 15))
        .build();
  }

  // Integration tests follow below

  @Test
  void shouldFetchEmployeeFromRedisOnSecondRequest() {

    // Arrange: Save directly into MySQL, bypassing cache
    Employee saved = employeeRepository.save(employee);

    // First request: Cache MISS
    Employee first = employeeService.getEmployeeById(saved.getId());

    assertNotNull(first);
    assertEquals("Vishal Kumar", first.getName());

    // Verify employee is now in Redis
    Employee cached = employeeCache.get(saved.getId(), Employee.class);

    assertNotNull(cached);
    assertEquals("Vishal Kumar", cached.getName());

    // Delete directly from database
    employeeRepository.deleteById(saved.getId());

    // Second request: Must come from Redis
    Employee second = employeeService.getEmployeeById(saved.getId());

    assertNotNull(second);
    assertEquals("Vishal Kumar", second.getName());

    // Proves Redis supplied the cached value
    assertFalse(employeeRepository.existsById(saved.getId()));
  }


  @Test
  void shouldCacheEmployeeAfterCreation() {

    EmployeeRequest request = EmployeeRequest.builder().name("Vishal Kumar").email("vishal@example.com").department("Engineering").salary(new BigDecimal("85000")).joiningDate(LocalDate.of(2024, 1, 15)).build();

    Employee result = employeeService.createEmployee(request);

    assertNotNull(result.getId());

    Employee cached = employeeCache.get(result.getId(), Employee.class);

    assertNotNull(cached);
    assertEquals(result.getId(), cached.getId());
    assertEquals("Vishal Kumar", cached.getName());
  }

  @Test
  void shouldUpdateEmployeeCache() {

    Employee saved = employeeRepository.save(employee);

    // Populate cache
    employeeService.getEmployeeById(saved.getId());

    EmployeeRequest request = EmployeeRequest.builder().name("Vishal Updated").email("vishal@example.com").department("Backend Engineering").salary(new BigDecimal("95000")).joiningDate(LocalDate.of(2024, 1, 15)).build();

    // Update employee
    Employee updated = employeeService.updateEmployee(saved.getId(), request);

    assertEquals("Vishal Updated", updated.getName());

    // Verify Redis contains updated employee
    Employee cached = employeeCache.get(saved.getId(), Employee.class);

    assertNotNull(cached);
    assertEquals("Vishal Updated", cached.getName());
    assertEquals(new BigDecimal("95000"), cached.getSalary());

    // Delete DB record to prove subsequent read uses Redis
    employeeRepository.deleteById(saved.getId());

    Employee result = employeeService.getEmployeeById(saved.getId());

    assertEquals("Vishal Updated", result.getName());
  }

  @Test
  void shouldEvictEmployeeFromRedisAfterDeletion() {

    Employee saved = employeeRepository.save(employee);

    // Populate Redis
    employeeService.getEmployeeById(saved.getId());

    assertNotNull(employeeCache.get(saved.getId()));

    // Delete employee
    employeeService.deleteEmployee(saved.getId());

    // Verify cache eviction
    assertNull(employeeCache.get(saved.getId()));

    // Verify database deletion
    assertFalse(employeeRepository.existsById(saved.getId()));
  }


  @Test
  void shouldExpireEmployeeCacheAfterTtl() throws Exception {

    Employee saved = employeeRepository.save(employee);

    // Populate Redis
    Employee result = employeeService.getEmployeeById(saved.getId());

    assertNotNull(result);

    assertNotNull(employeeCache.get(saved.getId()));

    // Delete employee from MySQL
    employeeRepository.deleteById(saved.getId());

    // Wait for Redis TTL to expire
    Thread.sleep(3000);

    // Cache should have expired, so database lookup fails
    assertNull(employeeCache.get(saved.getId()));

    assertThrows(RuntimeException.class, () -> employeeService.getEmployeeById(saved.getId()));
  }


  @Test
  void shouldVerifyRedisConnectionAndCachedEmployee() {

    // 1. Verify Redis connection
    String ping = redisConnectionFactory
        .getConnection()
        .ping();

    assertEquals("PONG", ping);

    // 2. Create employee
    Employee saved = employeeRepository.save(employee);

    // 3. Fetch employee - cache MISS
    employeeService.getEmployeeById(saved.getId());

    // 4. Verify Redis contains employee key
    String key = "employees::" + saved.getId();

    assertTrue(redisTemplate.hasKey(key));

    // 5. Verify TTL
    Long ttl = redisTemplate.getExpire(key);

    assertNotNull(ttl);
    assertTrue(ttl > 0);

    System.out.println("Redis connection: " + ping);
    System.out.println("Redis key: " + key);
    System.out.println("Redis TTL: " + ttl + " seconds");
  }

  @Test
  void shouldReturnEmployeeFromRedisWithoutCallingDatabase() {

    Employee saved = employeeRepository.save(employee);

    // First request: MySQL -> Redis
    Employee first =
        employeeService.getEmployeeById(saved.getId());

    assertNotNull(first);

    // Confirm Redis has the employee
    String key = "employees::" + saved.getId();

    assertTrue(redisTemplate.hasKey(key));

    // Delete employee directly from database
    employeeRepository.deleteById(saved.getId());

    // Second request: Redis only
    Employee second =
        employeeService.getEmployeeById(saved.getId());

    assertNotNull(second);

    assertEquals(first.getId(), second.getId());
    assertEquals(first.getName(), second.getName());

    // Database no longer contains employee
    assertFalse(employeeRepository.existsById(saved.getId()));
  }

}

