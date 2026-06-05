package com.utility.billing.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * AOP aspect that logs HTTP request method, path, status, and duration.
 */
@Aspect
@Component
@Slf4j
public class LoggingAspect {

    @Around("within(com.utility.billing.controller..*)")
    public Object logControllerRequests(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        String method = "UNKNOWN";
        String path = "UNKNOWN";

        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            method = request.getMethod();
            path = request.getRequestURI();
        }

        Object result = joinPoint.proceed();
        long duration = System.currentTimeMillis() - start;

        int status = 200;
        if (attributes != null) {
            HttpServletResponse response = attributes.getResponse();
            if (response != null) {
                status = response.getStatus();
            }
        }

        log.info("HTTP {} {} - Status: {} - Duration: {}ms", method, path, status, duration);
        return result;
    }
}
