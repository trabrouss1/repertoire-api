package ci.trabrouss.repertoire.common.annotation;

import java.lang.annotation.*;

@Target({ ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Sensitive {
    SensitiveType type() default SensitiveType.FULL;
    String mask() default "******";
}

