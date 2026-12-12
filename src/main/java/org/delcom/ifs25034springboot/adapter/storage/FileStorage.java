package org.delcom.ifs25034springboot.adapter.storage;

import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Penyimpanan lokal untuk foto profil dan dokumen. Berkas dilayani di /uploads/**. */
public class FileStorage {
    static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final Set<String> EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    private final Path root;

    public FileStorage(Path root) {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new DomainException("Folder upload tidak dapat dibuat: " + root);
        }
        this.root = root.toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    /** Mengembalikan URL relatif, mis. /uploads/3f2a....png */
    public String store(String originalName, byte[] data) {
        if (data == null || data.length == 0) {
            throw new ValidationException("File kosong");
        }
        if (data.length > MAX_BYTES) {
            throw new ValidationException("Ukuran file maksimal 2 MB");
        }
        String ext = extension(originalName);
        if (!EXTENSIONS.contains(ext) || !looksLikeImage(data)) {
            throw new ValidationException("File harus gambar PNG, JPG, atau WEBP yang valid");
        }
        String fileName = UUID.randomUUID() + "." + ext;
        try {
            Files.write(root.resolve(fileName), data);
        } catch (IOException e) {
            throw new DomainException("Gagal menyimpan file");
        }
        return "/uploads/" + fileName;
    }

    static String extension(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** Memeriksa tanda tangan berkas (magic bytes) agar HTML/skrip tidak lolos dengan ekstensi gambar. */
    static boolean looksLikeImage(byte[] d) {
        boolean png = d.length >= 4 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G';
        boolean jpeg = d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF;
        boolean webp = d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P';
        return png || jpeg || webp;
    }
}
