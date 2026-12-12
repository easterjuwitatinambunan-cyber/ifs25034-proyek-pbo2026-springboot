package org.delcom.ifs25034springboot.domain.exception;

/** Data yang dicari tidak ada. */
public class EntityNotFoundException extends DomainException {
    private static final long serialVersionUID = 1L;

    public EntityNotFoundException(String message) {
        super(message);
    }
}
