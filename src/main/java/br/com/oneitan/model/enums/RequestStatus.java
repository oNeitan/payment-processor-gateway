package br.com.oneitan.model.enums;

public enum RequestStatus {
    PENDING("pending"),
    SUCCESS("success");

    private final String status;

    RequestStatus(String status) {
        this.status = status;
    }

    public String getName() {
        return status;
    }
}
