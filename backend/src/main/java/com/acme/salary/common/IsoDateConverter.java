package com.acme.salary.common;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.LocalDate;

/** Stores dates as ISO-8601 text: unambiguous in SQLite, and sorts correctly as text. */
@Converter
public class IsoDateConverter implements AttributeConverter<LocalDate, String> {
  @Override
  public String convertToDatabaseColumn(LocalDate date) {
    return date == null ? null : date.toString();
  }

  @Override
  public LocalDate convertToEntityAttribute(String text) {
    return text == null ? null : LocalDate.parse(text);
  }
}
