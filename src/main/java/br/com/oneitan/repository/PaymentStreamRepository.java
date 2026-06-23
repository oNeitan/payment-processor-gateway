package br.com.oneitan.repository;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.stream.StreamCommands;
import io.quarkus.redis.datasource.stream.StreamMessage;
import io.quarkus.redis.datasource.stream.XGroupCreateArgs;
import io.quarkus.redis.datasource.stream.XReadGroupArgs;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PaymentStreamRepository {

    private static final int DURATION_SEC = 5;
    private static final int QUEUE_READ_COUNT = 50;

    private final StreamCommands<String, String, String> streamCommands;

    private final String QUEUE_KEY = "payment:queue";

    public PaymentStreamRepository(RedisDataSource redisDataSource) {
        this.streamCommands = redisDataSource.stream(String.class, String.class, String.class);
    }

    public void addToQueue(String correlationId, String amountAsString) {
        Map<String, String> message = Map.of(
            "amount", amountAsString,
            "correlationId", correlationId
        );

        streamCommands.xadd(QUEUE_KEY, message);
    }

    public List<StreamMessage<String, String, String>> readFromQueue(String consumerGroup, String consumerName) {
        XReadGroupArgs args = new XReadGroupArgs().block(Duration.ofSeconds(DURATION_SEC)).count(QUEUE_READ_COUNT);

        return streamCommands.xreadgroup(consumerGroup, consumerName, QUEUE_KEY, ">", args);
    }

    public void acknowledgeMessage(String messageId) {
        streamCommands.xack(QUEUE_KEY, messageId);
    }

    public void createConsumerGroup(String consumerGroup) {
        XGroupCreateArgs args = new XGroupCreateArgs().mkstream();

        //"$" consumes only new messages`, "0"consumes all
        streamCommands.xgroupCreate(QUEUE_KEY, consumerGroup, "$", args);
    }
} 
