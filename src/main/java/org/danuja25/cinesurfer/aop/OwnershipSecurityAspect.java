package org.danuja25.cinesurfer.aop;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

/**
 * AOP aspect that enforces resource ownership before allowing method execution.
 * Verifies that the currently authenticated user owns the target resource by
 * querying the database for a matching userId column on the resource entity.
 */
@Slf4j
@Aspect
@Component
public class OwnershipSecurityAspect {

    private final EntityManager entityManager;

    public OwnershipSecurityAspect(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Around("@annotation(org.danuja25.cinesurfer.aop.VerifyOwnership)")
    public Object verifyOwnership(ProceedingJoinPoint joinPoint) throws Throwable {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }

        String currentUsername = authentication.getName();

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        VerifyOwnership annotation = method.getAnnotation(VerifyOwnership.class);

        String idParamName = annotation.idParamName();
        Object resourceId = getParameterValue(method, joinPoint.getArgs(), idParamName);

        if (resourceId == null) {
            log.warn("Could not resolve resource ID parameter '{}' for ownership check", idParamName);
            throw new AccessDeniedException("Unable to verify resource ownership");
        }

        String resourceType = annotation.resourceType();
        log.debug("Verifying ownership of {} resource with ID {} for user {}",
                resourceType, resourceId, currentUsername);

        if (!isOwnedByUser(resourceType, resourceId, currentUsername)) {
            log.warn("User {} denied access to {} resource with ID {}",
                    currentUsername, resourceType, resourceId);
            throw new AccessDeniedException("User does not own this resource");
        }

        return joinPoint.proceed();
    }

    /**
     * Queries the database to verify that the resource is owned by the specified user.
     * Uses a convention-based approach: the entity table is expected to have a 'user_id'
     * column that stores the owner's username/keycloak ID.
     */
    private boolean isOwnedByUser(String resourceType, Object resourceId, String username) {
        String entityName = resourceType + "Entity";
        String jpql = "SELECT COUNT(e) FROM " + entityName + " e WHERE e.id = :id AND e.userId = :userId";

        try {
            Long count = entityManager.createQuery(jpql, Long.class)
                    .setParameter("id", resourceId)
                    .setParameter("userId", username)
                    .getSingleResult();
            return count > 0;
        } catch (NoResultException e) {
            return false;
        } catch (Exception e) {
            log.error("Failed to verify ownership for {} with ID {}: {}",
                    resourceType, resourceId, e.getMessage());
            // Fail closed — deny access if we can't verify ownership
            return false;
        }
    }

    private Object getParameterValue(Method method, Object[] args, String paramName) {
        Parameter[] parameters = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].getName().equals(paramName)) {
                return args[i];
            }
        }
        return null;
    }
}
