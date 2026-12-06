package com.relax.owl.requirement.service;

import lombok.Getter;

/** 可向用户展示的工单业务错误。 */
@Getter
public class RequirementException extends RuntimeException {
    private final int status;
    public RequirementException(int status, String message) {
        super(message);
        this.status = status;
    }
}
