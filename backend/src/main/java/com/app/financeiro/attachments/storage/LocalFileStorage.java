package com.app.financeiro.attachments.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Armazenamento local para desenvolvimento. Em produção, substituir por S3 (mesma interface). */
@Component
public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage(@Value("${app.storage.path:${java.io.tmpdir}/finmei-attachments}") String path) {
        this.root = Paths.get(path).toAbsolutePath().normalize();
    }

    @Override
    public void store(String key, byte[] content) throws IOException {
        Files.createDirectories(root);
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("Chave de armazenamento inválida");
        }
        Files.write(target, content);
    }

    @Override
    public byte[] load(String key) throws IOException {
        return Files.readAllBytes(root.resolve(key).normalize());
    }

    @Override
    public void delete(String key) throws IOException {
        Files.deleteIfExists(root.resolve(key).normalize());
    }
}
