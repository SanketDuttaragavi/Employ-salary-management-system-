package com.acme.salary.insights;

import com.acme.salary.insights.InsightDtos.CountryStats;
import com.acme.salary.insights.InsightDtos.Distribution;
import com.acme.salary.insights.InsightDtos.GroupStats;
import com.acme.salary.insights.InsightDtos.Overview;
import com.acme.salary.insights.InsightsService.Dimension;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/insights")
class InsightsController {

  private final InsightsService service;

  InsightsController(InsightsService service) {
    this.service = service;
  }

  @GetMapping("/overview")
  Overview overview() {
    return service.overview();
  }

  @GetMapping("/by-country")
  List<CountryStats> byCountry() {
    return service.byCountry();
  }

  @GetMapping("/by-job-title")
  List<GroupStats> byJobTitle(@RequestParam(required = false) String country) {
    return service.byGroup(Dimension.JOB_TITLE, country);
  }

  @GetMapping("/by-department")
  List<GroupStats> byDepartment(@RequestParam(required = false) String country) {
    return service.byGroup(Dimension.DEPARTMENT, country);
  }

  @GetMapping("/distribution")
  Distribution distribution(@RequestParam(required = false) String country) {
    return service.distribution(country);
  }
}
