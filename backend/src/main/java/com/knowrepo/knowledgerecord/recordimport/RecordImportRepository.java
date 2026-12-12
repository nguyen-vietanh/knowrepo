package com.knowrepo.knowledgerecord.recordimport;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface RecordImportRepository extends MongoRepository<RecordImport, String> {
}
