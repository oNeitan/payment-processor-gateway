package br.com.oneitan.model.enums;

public enum IdempotencyResultStatus {
    DUPLICATED("duplicated"),
    CREATED("created"),
    SUCCESS("success");

    private final String status;

    IdempotencyResultStatus(String status) {
        this.status = status;
    }

    public String getName() {
        return status;
    }
}
