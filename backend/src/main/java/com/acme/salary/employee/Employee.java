package com.acme.salary.employee;

import com.acme.salary.common.IsoDateConverter;
import com.acme.salary.domain.Currencies;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "employees")
public class Employee {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String employeeCode;
  private String fullName;
  private String email;
  private String jobTitle;
  private String department;
  private String country;
  private String currency;

  /** Annual salary in whole units of local currency. */
  private long salary;

  @Convert(converter = IsoDateConverter.class)
  private LocalDate hireDate;

  private String createdAt;
  private String updatedAt;

  @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<SalaryHistory> salaryHistory = new ArrayList<>();

  @PrePersist
  void onCreate() {
    createdAt = Instant.now().toString();
    updatedAt = createdAt;
  }

  @PreUpdate
  void onUpdate() {
    updatedAt = Instant.now().toString();
  }

  /** Salary converted to USD at the static FX rate, rounded to whole dollars. */
  public long salaryUsd() {
    return Math.round(Currencies.toUsd(salary, country));
  }

  /** Appends a history entry recording the current salary. */
  void recordSalary(String reason, LocalDate effectiveDate) {
    salaryHistory.add(new SalaryHistory(this, salary, currency, effectiveDate, reason));
  }

  public Long getId() {
    return id;
  }

  public String getEmployeeCode() {
    return employeeCode;
  }

  public void setEmployeeCode(String employeeCode) {
    this.employeeCode = employeeCode;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getJobTitle() {
    return jobTitle;
  }

  public void setJobTitle(String jobTitle) {
    this.jobTitle = jobTitle;
  }

  public String getDepartment() {
    return department;
  }

  public void setDepartment(String department) {
    this.department = department;
  }

  public String getCountry() {
    return country;
  }

  public void setCountry(String country) {
    this.country = country;
  }

  public String getCurrency() {
    return currency;
  }

  public void setCurrency(String currency) {
    this.currency = currency;
  }

  public long getSalary() {
    return salary;
  }

  public void setSalary(long salary) {
    this.salary = salary;
  }

  public LocalDate getHireDate() {
    return hireDate;
  }

  public void setHireDate(LocalDate hireDate) {
    this.hireDate = hireDate;
  }
}
