package mz.encomendas.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import mz.encomendas.service.Formatos;

import java.lang.annotation.*;

/** Telefone moçambicano: +258 (opcional), 9 dígitos, prefixos 82 a 87 (RN06, RF21). Vazio é aceite (usar @NotBlank). */
@Documented
@Constraint(validatedBy = TelefoneMz.Validador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface TelefoneMz {
    String message() default "Indique um telefone moçambicano válido (ex.: 84 123 4567)";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<TelefoneMz, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext ctx) {
            return valor == null || valor.isBlank() || Formatos.telefone(valor).isPresent();
        }
    }
}
