package br.com.oneitan.service;

import java.net.InetAddress;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.com.oneitan.repository.PaymentStreamRepository;
import io.quarkus.runtime.Startup;
import io.quarkus.redis.datasource.stream.StreamMessage;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class PaymentStreamConsumer {

    private final PaymentStreamRepository streamRepository;
    private final PaymentService service;

    private static final String CONSUMER_GROUP = "payment-processor-group";
    private String consumerName;

    private final ExecutorService virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();

    @Startup
    public void init() {
        createConsumerGroupIfNotExists();
        consumerName = resolveConsumerName();
        log.info("Initialized PaymentStreamConsumer with consumer name: {}", consumerName);

        Thread.startVirtualThread(() -> {
            consumeStream();
        });
    }

    private void consumeStream() {
        long threadId = Thread.currentThread().threadId();
        log.info("Stream consumer running on virtual thread - id: {}", threadId);

        log.info("Starting consumer {} in group {}", consumerName, CONSUMER_GROUP);

        while (!Thread.currentThread().isInterrupted()) {
            List<StreamMessage<String, String, String>> messages = streamRepository.readFromQueue(CONSUMER_GROUP, consumerName);
            if (messages == null || messages.isEmpty()) {
                continue;
            }

            for (StreamMessage<String, String, String> msg : messages) {
                virtualExecutor.submit(() -> {
                    long executorThreadId = Thread.currentThread().threadId();
                    log.info("Message processing on virtual thread - id: {}", executorThreadId);
                    try {
                        processMessage(msg);
                        streamRepository.acknowledgeMessage(msg.id());
                    } catch (Exception e) {
                        log.error("Error processing message {}", msg, e);
                    }
                });
            }
        }
    }

    @ActivateRequestContext
    public void processMessage(StreamMessage<String, String, String> msg){
        Map<String, String> payload = msg.payload();
        log.info("Processing message id={} payload={}", msg.id(), payload);

        var correlationId = payload.get("correlationId");
        var amountInCents = payload.get("amount");

        service.processPayment(correlationId, amountInCents);
    }

    @PreDestroy
    void shutdown() {
        try {
            virtualExecutor.shutdownNow();
        } catch (Exception e) {
            log.warn("Error shutting down virtual executor", e);
        }
    }

    private String resolveConsumerName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "worker-" + UUID.randomUUID().toString().substring(0, 8);
        }
    }

    private void createConsumerGroupIfNotExists() {
        try {
            streamRepository.createConsumerGroup(CONSUMER_GROUP);
            log.info("Consumer group '{}' created successfully", CONSUMER_GROUP);
        } catch (Exception e) {
            log.warn("Consumer group already exists or error creating group. Message: {}", e.getMessage());
        }
    }

    
}
