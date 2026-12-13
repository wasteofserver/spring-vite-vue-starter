package com.castro.castro_modulith.config;

import io.sentry.Breadcrumb;
import io.sentry.Sentry;
import io.sentry.SentryLevel;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/**
 * Makes sure we add breadcrumbs for Sentry debug class
 */
@Aspect
@Component
public class MethodBreadcrumbAspect {

    @Before("within(com.castro.castro_modulith..*) && !within(com.castro.castro_modulith.config.MethodBreadcrumbAspect)")
    public void beforeMethod(JoinPoint joinPoint) {
        Breadcrumb breadcrumb = new Breadcrumb();
        breadcrumb.setCategory("method");
        breadcrumb.setMessage("Entering " + joinPoint.getSignature().toShortString());
        breadcrumb.setLevel(SentryLevel.INFO);
        breadcrumb.setData("argsCount", joinPoint.getArgs().length);
        Sentry.addBreadcrumb(breadcrumb);
    }

    @AfterThrowing(pointcut = "within(com.castro.castro_modulith..*) && !within(com.castro.castro_modulith.config.MethodBreadcrumbAspect)", throwing = "ex")
    public void afterThrowing(JoinPoint joinPoint, Throwable ex) {
        Breadcrumb breadcrumb = new Breadcrumb();
        breadcrumb.setCategory("method.error");
        breadcrumb.setMessage("Exception in " + joinPoint.getSignature().toShortString() + ": " + ex.getMessage());
        breadcrumb.setLevel(SentryLevel.ERROR);
        Sentry.addBreadcrumb(breadcrumb);
    }
}
