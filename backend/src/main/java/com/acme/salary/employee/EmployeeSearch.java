package com.acme.salary.employee;

import com.acme.salary.domain.Country;
import com.acme.salary.domain.Currencies;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Directory queries built with the Criteria API: dynamic filters, and sorting by a computed USD
 * salary in SQL so mixed currencies sort correctly and the database does the paging.
 */
@Component
class EmployeeSearch {

  private final EntityManager em;

  EmployeeSearch(EntityManager em) {
    this.em = em;
  }

  record Result(List<Employee> items, long total) {}

  Result search(EmployeeQuery q) {
    CriteriaBuilder cb = em.getCriteriaBuilder();

    CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
    Root<Employee> countRoot = countQuery.from(Employee.class);
    countQuery.select(cb.count(countRoot)).where(filters(cb, countRoot, q));
    long total = em.createQuery(countQuery).getSingleResult();

    CriteriaQuery<Employee> pageQuery = cb.createQuery(Employee.class);
    Root<Employee> root = pageQuery.from(Employee.class);
    Expression<?> sortKey = sortExpression(cb, root, q.sort());
    pageQuery
        .select(root)
        .where(filters(cb, root, q))
        .orderBy(
            q.descending() ? cb.desc(sortKey) : cb.asc(sortKey),
            cb.asc(root.get("id"))); // tiebreak => stable pagination
    List<Employee> items =
        em.createQuery(pageQuery)
            .setFirstResult((q.page() - 1) * q.pageSize())
            .setMaxResults(q.pageSize())
            .getResultList();
    return new Result(items, total);
  }

  private static Predicate[] filters(CriteriaBuilder cb, Root<Employee> e, EmployeeQuery q) {
    List<Predicate> p = new ArrayList<>();
    if (hasText(q.search())) {
      String term = "%" + q.search().trim().toLowerCase(Locale.ROOT) + "%";
      p.add(
          cb.or(
              cb.like(cb.lower(e.get("fullName")), term),
              cb.like(cb.lower(e.get("email")), term),
              cb.like(cb.lower(e.get("employeeCode")), term)));
    }
    if (hasText(q.country())) {
      p.add(cb.equal(e.get("country"), q.country().trim().toUpperCase(Locale.ROOT)));
    }
    if (hasText(q.department())) {
      p.add(cb.equal(e.get("department"), q.department()));
    }
    if (hasText(q.jobTitle())) {
      p.add(cb.equal(e.get("jobTitle"), q.jobTitle()));
    }
    return p.toArray(Predicate[]::new);
  }

  /** CASE country WHEN 'IN' THEN salary * 0.012 ... END, or a plain column. */
  private static Expression<?> sortExpression(
      CriteriaBuilder cb, Root<Employee> e, SortField sort) {
    if (sort != SortField.SALARY_USD) {
      return e.get(sort.attribute());
    }
    Expression<Double> salary = cb.toDouble(e.get("salary"));
    CriteriaBuilder.SimpleCase<String, Double> usd = cb.selectCase(e.get("country"));
    for (Country c : Currencies.all()) {
      usd.when(c.code(), cb.prod(salary, c.usdPerUnit()));
    }
    return usd.otherwise(cb.nullLiteral(Double.class));
  }

  private static boolean hasText(String s) {
    return s != null && !s.isBlank();
  }
}
