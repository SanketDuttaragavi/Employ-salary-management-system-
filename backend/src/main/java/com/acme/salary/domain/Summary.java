package com.acme.salary.domain;

/** Summary statistics; all values null when count is zero. */
public record Summary(
    int count, Double min, Double max, Double mean, Double median, Double p25, Double p75) {

  public static final Summary EMPTY = new Summary(0, null, null, null, null, null, null);
}
