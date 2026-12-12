package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;

/** Pemilih gambar (PNG/JPG/WEBP, maks 2 MB). Berkas baru disimpan ke FileStorage hanya saat formulir dikirim. */
class ImageUpload extends Div {
    private byte[] data;
    private String fileName;

    ImageUpload() {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            this.fileName = metadata.fileName();
            this.data = bytes;
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(2 * 1024 * 1024);
        upload.addFileRemovedListener(e -> {
            this.fileName = null;
            this.data = null;
        });
        add(upload);
    }

    /** Mengembalikan URL berkas tersimpan, atau null bila tidak ada berkas dipilih. */
    String storeIfPresent(FileStorage storage) {
        return data == null ? null : storage.store(fileName, data);
    }
}
