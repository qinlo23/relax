package com.relax.owl.requirement.controller;

import com.relax.owl.common.result.Result;
import com.relax.owl.requirement.service.RequirementException;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** 复用统一响应格式，并保留冲突等 HTTP 语义。 */
@Order(-10)
@RestControllerAdvice(basePackages = "com.relax.owl.requirement")
public class RequirementExceptionHandler {
    @ExceptionHandler(RequirementException.class)
    public ResponseEntity<Result<?>> handle(RequirementException error) {
        return ResponseEntity.status(error.getStatus()).body(Result.fail(error.getStatus(), error.getMessage()));
    }
}
