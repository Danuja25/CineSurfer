package org.danuja25.cinesurfer.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to enforce that the currently authenticated user owns the target resource
 * before allowing method execution.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface VerifyOwnership {
    /**
     * The type of the resource to check ownership for (e.g., "WatchList").
     */
    String resourceType();

    /**
     * The name of the method parameter that represents the resource ID.
     */
    String idParamName() default "id";
}
