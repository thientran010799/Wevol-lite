package com.wevol.savings.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;

/** Fixed date limits, both inclusive. Rules that depend on today are checked in the service. */
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateBetween.Validator.class)
@interface DateBetween {

    String min() default "1900-01-01";

    String max() default "9999-12-31";

    String message() default "Date must be 1900-01-01 or later";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<DateBetween, LocalDate> {

        private LocalDate min;
        private LocalDate max;

        @Override
        public void initialize(DateBetween limits) {
            min = LocalDate.parse(limits.min());
            max = LocalDate.parse(limits.max());
        }

        @Override
        public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
            return value == null || (!value.isBefore(min) && !value.isAfter(max));
        }
    }
}
