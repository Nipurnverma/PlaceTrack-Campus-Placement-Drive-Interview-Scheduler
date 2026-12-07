package com.example.placetrack.exception;
import java.util.List;
public class NotEligibleException extends RuntimeException {
    private final List<String> reasons;
    public NotEligibleException(String message, List<String> reasons) {
        super(message); this.reasons = reasons == null ? List.of() : List.copyOf(reasons);
    }
    public List<String> getReasons() { return reasons; }
}
