package com.infosys.vms.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    @Before("execution(* com.infosys.vms.service..*(..))")
    public void logMethodEntry(JoinPoint joinPoint) {
        log.debug("Entering: {}", joinPoint.getSignature().toShortString());
    }

    @AfterThrowing(pointcut = "execution(* com.infosys.vms.service..*(..))", throwing = "ex")
    public void logServiceExceptions(JoinPoint joinPoint, Exception ex) {
        log.error("Exception in {} | Message: {} | Time: {}",
                joinPoint.getSignature().toShortString(), ex.getMessage(), LocalDateTime.now());
    }
}
