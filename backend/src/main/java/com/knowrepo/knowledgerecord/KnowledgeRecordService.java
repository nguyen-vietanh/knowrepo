package com.knowrepo.knowledgerecord;

import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeRecordService {

	KnowledgeRecordRepository knowledgeRecordRepository;
	KnowledgeSetService knowledgeSetService;
	VectorStore vectorStore;

	/**
	 * @throws ApiException {@code RECORD_NOT_FOUND} if the record does not exist
	 */
	public KnowledgeRecordResponse get(String id) {
		KnowledgeRecord knowledgeRecord = requireRecord(id);
		KnowledgeSet set = this.knowledgeSetService.get(knowledgeRecord.getSetId());
		return KnowledgeRecordResponse.from(knowledgeRecord, set.getFields());
	}

	/**
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 * @throws com.knowrepo.error.ValuesValidationException if the values do not match the set's fields
	 */
	public KnowledgeRecordResponse create(String setId, KnowledgeRecordRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(setId);
		knowledgeRecord.setValues(RecordValues.toStored(set.getFields(), request.values()));
		return KnowledgeRecordResponse.from(this.knowledgeRecordRepository.save(knowledgeRecord), set.getFields());
	}

	/**
	 * @throws ApiException {@code RECORD_NOT_FOUND} if the record does not exist
	 * @throws com.knowrepo.error.ValuesValidationException if the values do not match the set's fields
	 */
	public KnowledgeRecordResponse update(String id, KnowledgeRecordRequest request) {
		KnowledgeRecord knowledgeRecord = requireRecord(id);
		KnowledgeSet set = this.knowledgeSetService.get(knowledgeRecord.getSetId());
		knowledgeRecord.setValues(RecordValues.toStored(set.getFields(), request.values()));
		knowledgeRecord.getEmbedding().setStatus(EmbeddingStatus.PENDING);
		knowledgeRecord.getEmbedding().setError(null);
		return KnowledgeRecordResponse.from(this.knowledgeRecordRepository.save(knowledgeRecord), set.getFields());
	}

	/**
	 * Deletes the record's Qdrant points first, then the record.
	 *
	 * @throws ApiException {@code RECORD_NOT_FOUND} if the record does not exist
	 */
	public void delete(String id) {
		requireRecord(id);
		this.vectorStore.delete(new FilterExpressionBuilder().eq("recordId", id).build());
		this.knowledgeRecordRepository.deleteById(id);
	}

	private KnowledgeRecord requireRecord(String id) {
		return this.knowledgeRecordRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.RECORD_NOT_FOUND,
				"Knowledge record " + id + " not found"));
	}
}
