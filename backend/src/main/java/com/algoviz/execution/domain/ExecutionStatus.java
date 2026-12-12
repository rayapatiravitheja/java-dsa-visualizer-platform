package com.algoviz.execution.domain;

public enum ExecutionStatus {
    QUEUED,
    COMPILING,
    RUNNING,
    COMPLETED,
    COMPILE_ERROR,
    WRONG_ANSWER,
    RUNTIME_ERROR,
    TIMEOUT,
    SECURITY_VIOLATION;

    public boolean isTerminal() {
        return this != QUEUED && this != COMPILING && this != RUNNING;
    }
}
