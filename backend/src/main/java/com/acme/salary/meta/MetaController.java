package com.acme.salary.meta;

import com.acme.salary.domain.Country;
import com.acme.salary.domain.Currencies;
import com.acme.salary.employee.EmployeeService;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class MetaController {

  private final EmployeeService employees;

  MetaController(EmployeeService employees) {
    this.employees = employees;
  }

  record Meta(
      List<Country> countries,
      List<String> departments,
      List<String> jobTitles,
      String fxRatesAsOf) {}

  /** Options for filters and forms. */
  @GetMapping("/meta")
  Meta meta() {
    return new Meta(
        Currencies.all().stream().sorted(Comparator.comparing(Country::name)).toList(),
        employees.departments(),
        employees.jobTitles(),
        Currencies.FX_RATES_AS_OF);
  }

  @GetMapping("/health")
  Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
