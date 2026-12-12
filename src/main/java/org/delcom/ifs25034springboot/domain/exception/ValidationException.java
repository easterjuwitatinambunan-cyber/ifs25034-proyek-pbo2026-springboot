package org.delcom.ifs25034springboot.domain.exception;

/** Input atau keluaran AI tidak memenuhi aturan. */
public class ValidationException extends DomainException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
