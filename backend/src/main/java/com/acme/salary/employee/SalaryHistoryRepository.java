package com.acme.salary.employee;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SalaryHistoryRepository extends JpaRepository<SalaryHistory, Long> {

  @Query(
      "select h from SalaryHistory h where h.employee.id = :employeeId"
          + " order by h.effectiveDate desc, h.id desc")
  List<SalaryHistory> findNewestFirst(Long employeeId);
}
