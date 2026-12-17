package com.acme.salary.employee;

import com.acme.salary.domain.SupportedCountry;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/** Request/response records: the API contract (JSON is snake_case, see application.properties). */
public final class Dtos {

  private Dtos() {}

  static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

  /** Allows null (field omitted in a partial update) but rejects blank strings. */
  static final String NOT_BLANK_IF_PRESENT = "(?s).*\\S.*";

  static final long MAX_SALARY = 1_000_000_000L;

  public record EmployeeCreate(
      @NotBlank @Size(max = 200) String fullName,
      @NotBlank @Size(max = 254) @Pattern(regexp = EMAIL, message = "must be a valid email")
          String email,
      @NotBlank @Size(max = 100) String jobTitle,
      @NotBlank @Size(max = 100) String department,
      @NotNull @SupportedCountry String country,
      @NotNull @Positive @Max(MAX_SALARY) Long salary,
      @NotNull @PastOrPresent LocalDate hireDate) {}

  /**
   * Partial update of profile fields. Salary normally changes through the dedicated endpoint (so a
   * reason is recorded). The exception is a move to a country with a different currency: the old
   * amount is meaningless there, so the new salary must be sent in the same request.
   */
  public record EmployeeUpdate(
      @Size(max = 200) @Pattern(regexp = NOT_BLANK_IF_PRESENT, message = "must not be blank")
          String fullName,
      @Size(max = 254) @Pattern(regexp = EMAIL, message = "must be a valid email") String email,
      @Size(max = 100) @Pattern(regexp = NOT_BLANK_IF_PRESENT, message = "must not be blank")
          String jobTitle,
      @Size(max = 100) @Pattern(regexp = NOT_BLANK_IF_PRESENT, message = "must not be blank")
          String department,
      @SupportedCountry String country,
      @PastOrPresent LocalDate hireDate,
      @Positive @Max(MAX_SALARY) Long salary) {}

  public record SalaryChange(
      @NotNull @Positive @Max(MAX_SALARY) Long salary,
      @NotBlank @Size(max = 200) String reason,
      LocalDate effectiveDate) {}

  public record EmployeeResponse(
      long id,
      String employeeCode,
      String fullName,
      String email,
      String jobTitle,
      String department,
      String country,
      String currency,
      long salary,
      long salaryUsd,
      LocalDate hireDate) {

    public static EmployeeResponse of(Employee e) {
      return new EmployeeResponse(
          e.getId(),
          e.getEmployeeCode(),
          e.getFullName(),
          e.getEmail(),
          e.getJobTitle(),
          e.getDepartment(),
          e.getCountry(),
          e.getCurrency(),
          e.getSalary(),
          e.salaryUsd(),
          e.getHireDate());
    }
  }

  public record PageResponse<T>(List<T> items, long total, int page, int pageSize) {}

  public record SalaryHistoryResponse(
      long id, long salary, String currency, LocalDate effectiveDate, String reason) {

    public static SalaryHistoryResponse of(SalaryHistory h) {
      return new SalaryHistoryResponse(
          h.getId(), h.getSalary(), h.getCurrency(), h.getEffectiveDate(), h.getReason());
    }
  }
}
