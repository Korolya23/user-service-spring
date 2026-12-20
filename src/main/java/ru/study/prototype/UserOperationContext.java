package ru.study.prototype;

import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class UserOperationContext {

    private final String operationId = UUID.randomUUID().toString();
    private final LocalDateTime startedAt = LocalDateTime.now();

    public String getOperationId() {
        return operationId;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }
}