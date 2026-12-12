package com.knowrepo.knowledgerecord.recordimport;

import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;
import com.knowrepo.knowledgeset.KnowledgeSetService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordImportService {

	RecordImportRepository recordImportRepository;
	RecordImportFileStore recordImportFileStore;
	RecordImportQueue recordImportQueue;
	KnowledgeSetService knowledgeSetService;

	/**
	 * Stores the file, then saves a {@code PENDING} import and queues it. The file is not read here.
	 *
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 */
	public RecordImportResponse start(String setId, MultipartFile file) {
		this.knowledgeSetService.get(setId);
		RecordImport recordImport = new RecordImport();
		recordImport.setId(new ObjectId().toHexString());
		recordImport.setSetId(setId);
		recordImport.setFileName(file.getOriginalFilename());
		this.recordImportFileStore.save(recordImport.getId(), file);
		RecordImport saved = this.recordImportRepository.save(recordImport);
		this.recordImportQueue.enqueue(saved.getId());
		return RecordImportResponse.from(saved);
	}

	/**
	 * @throws ApiException {@code IMPORT_NOT_FOUND} if the import does not exist
	 */
	public RecordImportResponse get(String id) {
		return this.recordImportRepository.findById(id)
			.map(RecordImportResponse::from)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.IMPORT_NOT_FOUND,
				"Record import " + id + " not found"));
	}
}
