package com.app.financeiro.attachments.storage;

import java.io.IOException;

/** Abstração para trocar armazenamento local por Amazon S3 sem mudar os serviços. */
public interface FileStorage {

    void store(String key, byte[] content) throws IOException;

    byte[] load(String key) throws IOException;

    void delete(String key) throws IOException;
}
