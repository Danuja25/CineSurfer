package org.danuja25.cinesurfer.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

@ExtendWith(MockitoExtension.class)
public class OwnershipSecurityAspectTest {

    @InjectMocks
    private OwnershipSecurityAspect aspect;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private MethodSignature methodSignature;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @Mock
    private EntityManager entityManager;

    @Mock
    private TypedQuery<Long> typedQuery;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testVerifyOwnershipUnauthenticated() {
        when(securityContext.getAuthentication()).thenReturn(null);

        AccessDeniedException exception = assertThrows(AccessDeniedException.class, () -> {
            aspect.verifyOwnership(joinPoint);
        });

        assertEquals("User is not authenticated", exception.getMessage());
        verifyNoInteractions(joinPoint);
    }

    @Test
    void testVerifyOwnershipNotAuthenticated() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(false);

        AccessDeniedException exception = assertThrows(AccessDeniedException.class, () -> {
            aspect.verifyOwnership(joinPoint);
        });

        assertEquals("User is not authenticated", exception.getMessage());
        verifyNoInteractions(joinPoint);
    }

    @Test
    void testVerifyOwnershipSuccess() throws Throwable {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("testuser");

        when(joinPoint.getSignature()).thenReturn(methodSignature);
        
        Method method = TestTargetClass.class.getMethod("targetMethod", Long.class);
        when(methodSignature.getMethod()).thenReturn(method);
        
        when(joinPoint.getArgs()).thenReturn(new Object[]{123L});
        when(joinPoint.proceed()).thenReturn("success");

        when(entityManager.createQuery(anyString(), eq(Long.class))).thenReturn(typedQuery);
        when(typedQuery.setParameter(anyString(), any())).thenReturn(typedQuery);
        when(typedQuery.getSingleResult()).thenReturn(1L);

        Object result = aspect.verifyOwnership(joinPoint);

        assertEquals("success", result);
        verify(joinPoint).proceed();
    }

    // Dummy class to simulate a method with @VerifyOwnership annotation
    private static class TestTargetClass {
        @VerifyOwnership(resourceType = "WatchList", idParamName = "id")
        public void targetMethod(Long id) {
        }
    }
}
