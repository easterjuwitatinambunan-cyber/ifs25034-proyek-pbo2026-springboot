package org.delcom.ifs25034springboot.domain.entity;

/** Kontrak minimal entity yang disimpan oleh IRepository. */
public interface Identifiable<ID> {
    ID getId();

    void setId(ID id);
}
