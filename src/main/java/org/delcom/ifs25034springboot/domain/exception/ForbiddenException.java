package org.delcom.ifs25034springboot.domain.exception;

/** Pengguna tidak berhak melakukan aksi (mis. Admin mengubah berkas petugas). */
public class ForbiddenException extends DomainException {
    private static final long serialVersionUID = 1L;

    public ForbiddenException(String message) {
        super(message);
    }
}
