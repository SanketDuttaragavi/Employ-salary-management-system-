package com.acme.salary.employee;

import java.util.Arrays;
import java.util.Optional;

/** Whitelisted sort keys: the API name and the entity attribute (null = computed). */
public enum SortField {
  FULL_NAME("full_name", "fullName"),
  EMPLOYEE_CODE("employee_code", "employeeCode"),
  JOB_TITLE("job_title", "jobTitle"),
  DEPARTMENT("department", "department"),
  COUNTRY("country", "country"),
  HIRE_DATE("hire_date", "hireDate"),
  SALARY("salary", "salary"),
  SALARY_USD("salary_usd", null);

  private final String param;
  private final String attribute;

  SortField(String param, String attribute) {
    this.param = param;
    this.attribute = attribute;
  }

  public String attribute() {
    return attribute;
  }

  public static Optional<SortField> fromParam(String value) {
    return Arrays.stream(values()).filter(f -> f.param.equals(value)).findFirst();
  }
}
