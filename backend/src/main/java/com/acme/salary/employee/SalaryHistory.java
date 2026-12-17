package com.acme.salary.employee;

import com.acme.salary.common.IsoDateConverter;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/** Append-only record of an employee's salary at a point in time. */
@Entity
@Table(name = "salary_history")
public class SalaryHistory {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "employee_id")
  private Employee employee;

  private long salary;
  private String currency;

  @Convert(converter = IsoDateConverter.class)
  private LocalDate effectiveDate;

  private String reason;
  private String createdAt;

  protected SalaryHistory() {}

  SalaryHistory(
      Employee employee, long salary, String currency, LocalDate effectiveDate, String reason) {
    this.employee = employee;
    this.salary = salary;
    this.currency = currency;
    this.effectiveDate = effectiveDate;
    this.reason = reason;
  }

  @PrePersist
  void onCreate() {
    createdAt = Instant.now().toString();
  }

  public Long getId() {
    return id;
  }

  public long getSalary() {
    return salary;
  }

  public String getCurrency() {
    return currency;
  }

  public LocalDate getEffectiveDate() {
    return effectiveDate;
  }

  public String getReason() {
    return reason;
  }
}
