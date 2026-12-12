package com.knowrepo.knowledgerecord.recordimport;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.knowrepo.error.ErrorDetail;
import com.knowrepo.error.ValuesValidationException;
import com.knowrepo.knowledgerecord.KnowledgeRecordService;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

/**
 * Processes one record import: checks every row of its file, and only when there is no error saves all records.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordImportWorker {

	RecordImportRepository recordImportRepository;
	RecordImportFileStore recordImportFileStore;
	KnowledgeSetService knowledgeSetService;
	KnowledgeRecordService knowledgeRecordService;

	/**
	 * Does nothing if the import no longer exists or is not {@code PENDING}, so a message delivered twice
	 * imports nothing twice. The file is deleted once the import has been processed.
	 */
	public void process(String importId) {
		this.recordImportRepository.findById(importId)
			.filter(recordImport -> recordImport.getStatus() == RecordImportStatus.PENDING)
			.ifPresent(this::process);
	}

	private void process(RecordImport pending) {
		RecordImport recordImport = save(pending, RecordImportStatus.PROCESSING);
		try {
			KnowledgeSet set = this.knowledgeSetService.get(recordImport.getSetId());
			byte[] csv = this.recordImportFileStore.read(recordImport.getId());
			saveRecords(recordImport, set, RecordCsvReader.read(csv, set.getFields()));
		} catch (ValuesValidationException exception) {
			markFailed(recordImport, exception.getDetails());
		} catch (RuntimeException exception) {
			log.error("Record import {} failed", recordImport.getId(), exception);
			markFailed(recordImport, List.of());
		} finally {
			this.recordImportFileStore.delete(recordImport.getId());
		}
	}

	/**
	 * Saves the records and marks the import {@code DONE}. On failure some records may already be saved,
	 * so the import is left {@code PROCESSING} rather than reported {@code FAILED}.
	 */
	private void saveRecords(RecordImport recordImport, KnowledgeSet set, List<Map<String, Object>> storedValues) {
		try {
			recordImport.setImportedCount(this.knowledgeRecordService.createAll(set, storedValues));
			save(recordImport, RecordImportStatus.DONE);
		} catch (RuntimeException exception) {
			log.error("Saving the records of import {} failed; it stays PROCESSING", recordImport.getId(), exception);
		}
	}

	private void markFailed(RecordImport recordImport, List<ErrorDetail> errors) {
		recordImport.setErrors(errors);
		save(recordImport, RecordImportStatus.FAILED);
	}

	private RecordImport save(RecordImport recordImport, RecordImportStatus status) {
		recordImport.setStatus(status);
		return this.recordImportRepository.save(recordImport);
	}
}
