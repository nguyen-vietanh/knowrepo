package com.knowrepo.knowledgeset.contenttemplate;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorDetail;
import com.knowrepo.error.FieldErrorCode;
import com.knowrepo.error.ValuesValidationException;
import com.knowrepo.knowledgerecord.KnowledgeRecord;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgerecord.embedding.EmbeddingStatus;
import com.knowrepo.knowledgerecord.embedding.RecordEmbeddingQueue;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgeset.KnowledgeSetService;
import com.knowrepo.knowledgeset.field.KnowledgeField;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ContentTemplateService {

	KnowledgeSetService knowledgeSetService;
	KnowledgeSetRepository knowledgeSetRepository;
	KnowledgeRecordRepository knowledgeRecordRepository;
	RecordEmbeddingQueue recordEmbeddingQueue;

	/**
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 */
	public ContentTemplateResponse get(String setId) {
		return ContentTemplateResponse.from(this.knowledgeSetService.get(setId));
	}

	/**
	 * Replaces the content template of a set, stored exactly as sent. When the
	 * template changes, every record of the set goes back to {@code PENDING}. The first template of
	 * a set also queues the set's {@code PENDING} records for embedding.
	 *
	 * @throws ApiException               {@code SET_NOT_FOUND} if the set does not exist
	 * @throws ValuesValidationException {@code UNKNOWN_PLACEHOLDER} for each placeholder
	 *                                    that is not a field key of the set
	 */
	public ContentTemplateResponse update(String setId, ContentTemplateRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		rejectUnknownPlaceholders(set, request.contentTemplate());
		String previous = set.getContentTemplate();
		set.setContentTemplate(request.contentTemplate());
		KnowledgeSet saved = this.knowledgeSetRepository.save(set);
		if (!Objects.equals(previous, request.contentTemplate())) {
			this.knowledgeRecordRepository.markAllPendingBySetId(setId);
		}
		if (previous == null) {
			enqueuePendingRecords(setId);
		}
		return ContentTemplateResponse.from(saved);
	}

	private void enqueuePendingRecords(String setId) {
		this.knowledgeRecordRepository.findBySetIdAndEmbeddingStatus(setId, EmbeddingStatus.PENDING).stream()
			.map(KnowledgeRecord::getId)
			.forEach(this.recordEmbeddingQueue::enqueue);
	}

	private void rejectUnknownPlaceholders(KnowledgeSet set, String contentTemplate) {
		List<String> keys = set.getFields().stream().map(KnowledgeField::key).toList();
		List<ErrorDetail> details = ContentTemplatePlaceholders.findAll(contentTemplate).stream()
			.filter(placeholder -> !keys.contains(placeholder))
			.map(this::unknownPlaceholder)
			.toList();
		if (!details.isEmpty()) {
			throw new ValuesValidationException(details);
		}
	}

	private ErrorDetail unknownPlaceholder(String placeholder) {
		return new ErrorDetail(FieldErrorCode.UNKNOWN_PLACEHOLDER, List.of("contentTemplate"),
			Map.of("placeholder", placeholder));
	}
}
