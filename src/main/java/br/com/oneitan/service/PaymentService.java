package br.com.oneitan.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import br.com.oneitan.integration.ProcessorGateway;
import br.com.oneitan.model.dto.ProcessorRequestDto;
import br.com.oneitan.repository.PaymentRepository;
import br.com.oneitan.repository.PaymentRepository.PaymentDto;
import br.com.oneitan.repository.PaymentStreamRepository;
import br.com.oneitan.model.dto.PaymentRequestDto;
import br.com.oneitan.model.dto.PaymentsSummaryDto;
import br.com.oneitan.model.dto.PaymentsSummaryDto.DefaultSummary;
import br.com.oneitan.model.dto.PaymentsSummaryDto.FallbackSummary;
import br.com.oneitan.model.enums.ServerContext;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class PaymentService {

    private final PaymentStreamRepository queueRepository;
    private final ProcessorGateway gateway;
    private final PaymentRepository repository;
    private Semaphore semaphore;
    
    @ConfigProperty(name = "concurrent.requests.limit")
    private int concurrentRequestsLimit;

    @PostConstruct
    void init() {
        semaphore = new Semaphore(concurrentRequestsLimit);
    }

    public void addPaymentToQueue(PaymentRequestDto request) {
        var amountLong = convertToLong(request.amount());

        queueRepository.addToQueue(request.correlationId(), amountLong.toString());
    }

    public void processPayment(String correlationId, String amountInCents) {
        var amountInDecimal = convertToBigDecimal(Long.valueOf(amountInCents));

        try {
            semaphore.acquire();

            var processorRequest = new ProcessorRequestDto(correlationId, amountInDecimal);
            gateway.postPayment(processorRequest);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Thread was interrupted while waiting for semaphore.", e);
        } catch (RuntimeException e) { // change to a specific excception
            log.error("Error processing payment with id {}: {}", correlationId, e.getMessage(), e);
            throw e;
        } finally {
            semaphore.release();
        }
    }

    public void registerPayment(boolean isFallback, ProcessorRequestDto request) {
        String context = isFallback ? ServerContext.FALLBACK.getContext() : ServerContext.DEFAULT.getContext();

        var amountInCents = convertToLong(request.amount());
        var timestampInSec = request.requestedAt().getEpochSecond();
        repository.registerRequest(context, timestampInSec, new PaymentDto(request.correlationId(), amountInCents));
    }

    public PaymentsSummaryDto getPaymentsSummary(Instant startDate, Instant endDate) {
        if (startDate == null || endDate == null) {
            return getSummaryLifeTime();
        }

        return getSummaryByPeriod(startDate, endDate);
    }

    private PaymentsSummaryDto getSummaryLifeTime() {
        var defaultSummary = repository.getByServerContext(ServerContext.DEFAULT.getContext());
        var fallbackSummary = repository.getByServerContext(ServerContext.FALLBACK.getContext());
        
        return convertToPaymentsSummaryDto(defaultSummary, fallbackSummary);
    }

    private PaymentsSummaryDto getSummaryByPeriod(Instant startDate, Instant endDate) {
        var startSec = startDate.getEpochSecond();
        var endSec = endDate.getEpochSecond();

        var defaultSummary = repository.getByServerContextAndPeriod(ServerContext.DEFAULT.getContext(), startSec, endSec);
        var fallbackSummary = repository.getByServerContextAndPeriod(ServerContext.FALLBACK.getContext(), startSec, endSec);

        return convertToPaymentsSummaryDto(defaultSummary, fallbackSummary);
    }

    private PaymentsSummaryDto convertToPaymentsSummaryDto(List<PaymentDto> defaultPayments, List<PaymentDto> fallbackPayments) {
        var defaultAmount = defaultPayments.stream()
            .mapToLong(PaymentDto::amount)
            .sum();

        var fallbackAmount = fallbackPayments.stream()
            .mapToLong(PaymentDto::amount)
            .sum();

        return new PaymentsSummaryDto(
                new DefaultSummary(defaultPayments.size(), convertToBigDecimal(defaultAmount)),
                new FallbackSummary(fallbackPayments.size(), convertToBigDecimal(fallbackAmount))
        );
    }

    private Long convertToLong(BigDecimal amount) {
        if (amount == null) return null;

        return amount.setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact();
    }

    private BigDecimal convertToBigDecimal(Long amount) {
        if (amount == null) return null;

        return BigDecimal.valueOf(amount, 2);
    }
}