package com.acme.salary.employee;

/** Directory query: optional filters plus sort and paging (already validated). */
public record EmployeeQuery(
    String search,
    String country,
    String department,
    String jobTitle,
    SortField sort,
    boolean descending,
    int page,
    int pageSize) {}
