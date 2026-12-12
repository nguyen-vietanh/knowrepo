package com.knowrepo.knowledgerecord;

import java.util.List;
import java.util.Map;

import org.bson.types.ObjectId;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;
import com.knowrepo.knowledgerecord.embedding.EmbeddingStatus;
import com.knowrepo.knowledgerecord.embedding.RecordEmbeddingQueue;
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
	RecordEmbeddingQueue recordEmbeddingQueue;

	/**
	 * Lists the records of a set newest first, starting after the record {@code after} when given.
	 *
	 * @throws ApiException {@code BAD_REQUEST} if {@code after} is not a valid id,
	 * {@code SET_NOT_FOUND} if the set does not exist
	 */
	public KnowledgeRecordPageResponse list(String setId, String after, int size) {
		if (after != null && !ObjectId.isValid(after)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Cursor after is not a valid id");
		}
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		List<KnowledgeRecord> found = findPage(setId, after, Limit.of(size + 1));
		List<KnowledgeRecord> page = found.subList(0, Math.min(size, found.size()));
		String nextCursor = found.size() > size ? page.getLast().getId() : null;
		List<KnowledgeRecordResponse> items = page.stream()
			.map(knowledgeRecord -> KnowledgeRecordResponse.from(knowledgeRecord, set.getFields()))
			.toList();
		return new KnowledgeRecordPageResponse(items, nextCursor);
	}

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
		KnowledgeRecord saved = this.knowledgeRecordRepository.save(knowledgeRecord);
		if (hasContentTemplate(set)) {
			this.recordEmbeddingQueue.enqueue(saved.getId());
		}
		return KnowledgeRecordResponse.from(saved, set.getFields());
	}

	/**
	 * Saves one record per map of already checked values, then queues their embedding if the set has a content
	 * template.
	 *
	 * @return the number of records saved
	 */
	public int createAll(KnowledgeSet set, List<Map<String, Object>> storedValues) {
		List<KnowledgeRecord> knowledgeRecords = storedValues.stream()
			.map(values -> newRecord(set.getId(), values))
			.toList();
		List<KnowledgeRecord> saved = this.knowledgeRecordRepository.saveAll(knowledgeRecords);
		if (hasContentTemplate(set)) {
			saved.forEach(knowledgeRecord -> this.recordEmbeddingQueue.enqueue(knowledgeRecord.getId()));
		}
		return saved.size();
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

	private boolean hasContentTemplate(KnowledgeSet set) {
		return set.getContentTemplate() != null && !set.getContentTemplate().isBlank();
	}

	private KnowledgeRecord newRecord(String setId, Map<String, Object> values) {
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(setId);
		knowledgeRecord.setValues(values);
		return knowledgeRecord;
	}

	private List<KnowledgeRecord> findPage(String setId, String after, Limit limit) {
		if (after == null) {
			return this.knowledgeRecordRepository.findBySetIdOrderByIdDesc(setId, limit);
		}
		return this.knowledgeRecordRepository.findBySetIdAndIdLessThanOrderByIdDesc(setId, after, limit);
	}

	private KnowledgeRecord requireRecord(String id) {
		return this.knowledgeRecordRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.RECORD_NOT_FOUND,
				"Knowledge record " + id + " not found"));
	}
}
