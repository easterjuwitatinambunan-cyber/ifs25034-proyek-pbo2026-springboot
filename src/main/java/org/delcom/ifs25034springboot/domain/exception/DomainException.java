package org.delcom.ifs25034springboot.domain.exception;

/** Akar semua kesalahan bisnis. Dilempar use case dan ditangkap view untuk ditampilkan sebagai notifikasi. */
public class DomainException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DomainException(String message) {
        super(message);
    }
}
