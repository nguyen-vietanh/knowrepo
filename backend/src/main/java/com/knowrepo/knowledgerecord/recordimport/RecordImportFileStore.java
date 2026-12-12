package com.knowrepo.knowledgerecord.recordimport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

/**
 * Keeps each uploaded file on disk as {@code <importId>.csv} until the import is processed.
 */
@Component
@EnableConfigurationProperties(RecordImportProperties.class)
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordImportFileStore {

	private static final String FILE_EXTENSION = ".csv";

	RecordImportProperties recordImportProperties;

	public void save(String importId, MultipartFile file) {
		try {
			Files.createDirectories(this.recordImportProperties.directory());
			file.transferTo(pathOf(importId));
		} catch (IOException exception) {
			throw new UncheckedIOException("Could not save the file of import " + importId, exception);
		}
	}

	public byte[] read(String importId) {
		try {
			return Files.readAllBytes(pathOf(importId));
		} catch (IOException exception) {
			throw new UncheckedIOException("Could not read the file of import " + importId, exception);
		}
	}

	public void delete(String importId) {
		try {
			Files.deleteIfExists(pathOf(importId));
		} catch (IOException exception) {
			throw new UncheckedIOException("Could not delete the file of import " + importId, exception);
		}
	}

	private Path pathOf(String importId) {
		return this.recordImportProperties.directory().resolve(importId + FILE_EXTENSION);
	}
}
