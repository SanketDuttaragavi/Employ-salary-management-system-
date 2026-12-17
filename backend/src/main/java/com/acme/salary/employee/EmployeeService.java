package com.acme.salary.employee;

import com.acme.salary.common.BusinessRuleException;
import com.acme.salary.common.ConflictException;
import com.acme.salary.common.NotFoundException;
import com.acme.salary.domain.Currencies;
import com.acme.salary.employee.Dtos.EmployeeCreate;
import com.acme.salary.employee.Dtos.EmployeeUpdate;
import com.acme.salary.employee.Dtos.SalaryChange;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Employee use-cases: directory queries, CRUD, and salary changes that always write history. */
@Service
@Transactional
public class EmployeeService {

  public static final int MAX_PAGE_SIZE = 100;

  private final EmployeeRepository employees;
  private final SalaryHistoryRepository history;
  private final EmployeeSearch search;
  private final Clock clock;

  EmployeeService(
      EmployeeRepository employees,
      SalaryHistoryRepository history,
      EmployeeSearch search,
      Clock clock) {
    this.employees = employees;
    this.history = history;
    this.search = search;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public EmployeeSearch.Result list(EmployeeQuery query) {
    return search.search(query);
  }

  @Transactional(readOnly = true)
  public Employee get(long id) {
    return employees
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Employee " + id + " not found"));
  }

  public Employee create(EmployeeCreate in) {
    String email = normaliseEmail(in.email());
    if (employees.existsByEmail(email)) {
      throw new ConflictException("An employee with email " + email + " already exists");
    }
    Employee e = new Employee();
    e.setFullName(in.fullName().strip());
    e.setEmail(email);
    e.setJobTitle(in.jobTitle().strip());
    e.setDepartment(in.department().strip());
    e.setCountry(Currencies.get(in.country()).code());
    e.setCurrency(Currencies.currencyFor(in.country()));
    e.setSalary(in.salary());
    e.setHireDate(in.hireDate());
    // The readable code is derived from the generated id, so insert first with a unique
    // placeholder, then assign the final code in the same transaction.
    e.setEmployeeCode("PENDING-" + UUID.randomUUID());
    employees.saveAndFlush(e);
    e.setEmployeeCode("ACME-%06d".formatted(e.getId()));
    e.recordSalary("Initial salary", in.hireDate());
    return e;
  }

  public Employee update(long id, EmployeeUpdate in) {
    Employee e = get(id);
    String newCountry = in.country() == null ? e.getCountry() : Currencies.get(in.country()).code();
    String newCurrency = Currencies.currencyFor(newCountry);
    boolean currencyChanges = !newCurrency.equals(e.getCurrency());

    if (currencyChanges && in.salary() == null) {
      throw new BusinessRuleException(
          "Moving to %s changes the currency to %s; provide the new salary in that currency"
              .formatted(newCountry, newCurrency));
    }
    if (!currencyChanges && in.salary() != null) {
      throw new BusinessRuleException(
          "Use the salary change endpoint to change salary, so a reason is recorded");
    }
    if (in.email() != null) {
      String email = normaliseEmail(in.email());
      if (employees.existsByEmailAndIdNot(email, id)) {
        throw new ConflictException("An employee with email " + email + " already exists");
      }
      e.setEmail(email);
    }
    if (in.fullName() != null) e.setFullName(in.fullName().strip());
    if (in.jobTitle() != null) e.setJobTitle(in.jobTitle().strip());
    if (in.department() != null) e.setDepartment(in.department().strip());
    if (in.hireDate() != null) e.setHireDate(in.hireDate());
    e.setCountry(newCountry);
    e.setCurrency(newCurrency);
    if (currencyChanges) {
      e.setSalary(in.salary());
      e.recordSalary("Relocation to " + newCountry, today());
    }
    return e;
  }

  public Employee changeSalary(long id, SalaryChange in) {
    Employee e = get(id);
    if (in.salary() == e.getSalary()) {
      throw new BusinessRuleException("New salary is the same as the current salary");
    }
    LocalDate effective = in.effectiveDate() == null ? today() : in.effectiveDate();
    if (effective.isBefore(e.getHireDate())) {
      throw new BusinessRuleException("Effective date cannot be before the hire date");
    }
    e.setSalary(in.salary());
    e.recordSalary(in.reason().strip(), effective);
    return e;
  }

  @Transactional(readOnly = true)
  public List<SalaryHistory> salaryHistory(long id) {
    get(id);
    return history.findNewestFirst(id);
  }

  public void delete(long id) {
    employees.delete(get(id)); // cascades to salary history
  }

  @Transactional(readOnly = true)
  public List<String> departments() {
    return employees.distinctDepartments();
  }

  @Transactional(readOnly = true)
  public List<String> jobTitles() {
    return employees.distinctJobTitles();
  }

  private LocalDate today() {
    return LocalDate.now(clock);
  }

  private static String normaliseEmail(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }
}
