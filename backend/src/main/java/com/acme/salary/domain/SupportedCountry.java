package com.acme.salary.domain;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The value is an ISO country code ACME operates in (null is allowed; pair with @NotNull). */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SupportedCountry.Validator.class)
public @interface SupportedCountry {
  String message() default "unsupported country code";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  class Validator implements ConstraintValidator<SupportedCountry, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
      return value == null || Currencies.find(value).isPresent();
    }
  }
}
