package com.knowrepo.knowledgerecord.recordimport;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param directory where uploaded files wait until the worker has read them
 */
@ConfigurationProperties("knowrepo.record-import")
public record RecordImportProperties(Path directory) {
}
