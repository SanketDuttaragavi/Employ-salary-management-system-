package com.acme.salary.employee;

import com.acme.salary.common.BusinessRuleException;
import com.acme.salary.employee.Dtos.EmployeeCreate;
import com.acme.salary.employee.Dtos.EmployeeResponse;
import com.acme.salary.employee.Dtos.EmployeeUpdate;
import com.acme.salary.employee.Dtos.PageResponse;
import com.acme.salary.employee.Dtos.SalaryChange;
import com.acme.salary.employee.Dtos.SalaryHistoryResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP layer only: translate requests to service calls and entities to response records.
 *
 * <p>Not annotated with {@code @Validated}: Spring MVC's built-in method validation handles the
 * {@code @Min/@Max} parameters and reports them like body errors (see ApiExceptionHandler).
 */
@RestController
@RequestMapping("/api/employees")
class EmployeeController {

  private final EmployeeService service;

  EmployeeController(EmployeeService service) {
    this.service = service;
  }

  @GetMapping
  PageResponse<EmployeeResponse> list(
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String country,
      @RequestParam(required = false) String department,
      @RequestParam(name = "job_title", required = false) String jobTitle,
      @RequestParam(defaultValue = "full_name") String sort,
      @RequestParam(defaultValue = "asc") String order,
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(name = "page_size", defaultValue = "25")
          @Min(1)
          @Max(EmployeeService.MAX_PAGE_SIZE)
          int pageSize) {
    SortField sortField =
        SortField.fromParam(sort)
            .orElseThrow(() -> new BusinessRuleException("Unsupported sort field: " + sort));
    if (!order.equals("asc") && !order.equals("desc")) {
      throw new BusinessRuleException("order must be 'asc' or 'desc'");
    }
    var query =
        new EmployeeQuery(
            search, country, department, jobTitle, sortField, order.equals("desc"), page, pageSize);
    var result = service.list(query);
    return new PageResponse<>(
        result.items().stream().map(EmployeeResponse::of).toList(), result.total(), page, pageSize);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  EmployeeResponse create(@Valid @RequestBody EmployeeCreate body) {
    return EmployeeResponse.of(service.create(body));
  }

  @GetMapping("/{id}")
  EmployeeResponse get(@PathVariable long id) {
    return EmployeeResponse.of(service.get(id));
  }

  @PatchMapping("/{id}")
  EmployeeResponse update(@PathVariable long id, @Valid @RequestBody EmployeeUpdate body) {
    return EmployeeResponse.of(service.update(id, body));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable long id) {
    service.delete(id);
  }

  @PostMapping("/{id}/salary")
  EmployeeResponse changeSalary(@PathVariable long id, @Valid @RequestBody SalaryChange body) {
    return EmployeeResponse.of(service.changeSalary(id, body));
  }

  @GetMapping("/{id}/salary-history")
  List<SalaryHistoryResponse> salaryHistory(@PathVariable long id) {
    return service.salaryHistory(id).stream().map(SalaryHistoryResponse::of).toList();
  }
}
