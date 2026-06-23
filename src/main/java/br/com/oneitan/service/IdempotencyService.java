package br.com.oneitan.service;

import br.com.oneitan.model.enums.IdempotencyResultStatus;
import br.com.oneitan.model.enums.RequestStatus;
import br.com.oneitan.repository.IdempotencyRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class IdempotencyService {

    private final IdempotencyRepository repository;
    
    public IdempotencyResultStatus tryRegisterRequestId(String correlationId) {
        var status = repository.getRequestStatus(correlationId);
        
        if (RequestStatus.PENDING.getName().equals(status)) {
            return IdempotencyResultStatus.DUPLICATED;
        }

        if (RequestStatus.SUCCESS.getName().equals(status)) {
            return IdempotencyResultStatus.SUCCESS;
        }

        repository.registerRequest(correlationId);
        return IdempotencyResultStatus.CREATED;
    }
}
