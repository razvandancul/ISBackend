package com.is.backend.services.components;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Component
public class FileStorage {

    private final Path folder;

    public FileStorage(@Value("${app.upload-dir}") String dir) throws IOException {
        this.folder = Path.of(dir).toAbsolutePath();
        Files.createDirectories(folder);
    }

    public String save(MultipartFile file){
        String storedName = UUID.randomUUID().toString();

        try{
            file.transferTo(folder.resolve(storedName));
        }catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        return storedName;
    }

    public Resource load(String storedName){
        return new FileSystemResource(folder.resolve(storedName));
    }

    public void delete(String storedName){
        try{
            Files.deleteIfExists(folder.resolve(storedName));
        }catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
