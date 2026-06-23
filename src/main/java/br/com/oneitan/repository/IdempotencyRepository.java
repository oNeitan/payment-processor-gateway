package br.com.oneitan.repository;

import br.com.oneitan.model.enums.RequestStatus;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class IdempotencyRepository {

    private final ValueCommands<String, String> valueCommands;

    private final String PAYMENT_KEY_PREFIX = "request:idempotency:";

    public IdempotencyRepository(RedisDataSource redisDataSource) {
        this.valueCommands = redisDataSource.value(String.class);
    }

    public String getRequestStatus(String correlationId) {
        return valueCommands.get(PAYMENT_KEY_PREFIX + correlationId);
    }

    public void registerRequest(String correlationId) {
        valueCommands.set(PAYMENT_KEY_PREFIX + correlationId, RequestStatus.PENDING.getName());
    }

    public void markRequestAsSuccess(String correlationId) {
        valueCommands.set(PAYMENT_KEY_PREFIX + correlationId, RequestStatus.SUCCESS.getName());
    }
}
