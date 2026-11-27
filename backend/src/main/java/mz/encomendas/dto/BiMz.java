package mz.encomendas.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import mz.encomendas.service.Formatos;

import java.lang.annotation.*;

/** Número do BI: 12 dígitos seguidos de uma letra (RF21). Vazio é aceite (usar @NotBlank). */
@Documented
@Constraint(validatedBy = BiMz.Validador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface BiMz {
    String message() default "Número do BI inválido (12 dígitos e 1 letra, ex.: 110100123456A)";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<BiMz, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext ctx) {
            return valor == null || valor.isBlank() || Formatos.bi(valor).isPresent();
        }
    }
}
