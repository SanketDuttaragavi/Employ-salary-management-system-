package com.acme.salary.employee;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

  boolean existsByEmail(String email);

  boolean existsByEmailAndIdNot(String email, Long id);

  @Query("select distinct e.department from Employee e order by e.department")
  List<String> distinctDepartments();

  @Query("select distinct e.jobTitle from Employee e order by e.jobTitle")
  List<String> distinctJobTitles();
}
