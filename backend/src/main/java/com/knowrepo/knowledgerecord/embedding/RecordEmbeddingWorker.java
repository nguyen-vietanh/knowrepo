package com.knowrepo.knowledgerecord.embedding;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import com.knowrepo.knowledgerecord.KnowledgeRecord;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

/**
 * Embeds one knowledge record into Qdrant and records the outcome on the record.
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordEmbeddingWorker {

	private static final TokenTextSplitter TOKEN_TEXT_SPLITTER = TokenTextSplitter.builder().build();

	KnowledgeRecordRepository knowledgeRecordRepository;
	KnowledgeSetService knowledgeSetService;
	VectorStore vectorStore;

	/**
	 * Replaces the record's points with fresh chunks of its rendered content.
	 * Does nothing if the record no longer exists; a failure marks the record {@code FAILED}.
	 */
	public void embed(String recordId) {
		this.knowledgeRecordRepository.findById(recordId).ifPresent(this::embed);
	}

	private void embed(KnowledgeRecord knowledgeRecord) {
		markProcessing(knowledgeRecord);
		try {
			markDone(knowledgeRecord, replacePoints(knowledgeRecord));
		} catch (RuntimeException exception) {
			markFailed(knowledgeRecord, exception);
		}
	}

	private int replacePoints(KnowledgeRecord knowledgeRecord) {
		List<Document> chunks = split(knowledgeRecord);
		this.vectorStore.delete(new FilterExpressionBuilder().eq("recordId", knowledgeRecord.getId()).build());
		if (!chunks.isEmpty()) {
			this.vectorStore.add(chunks);
		}
		return chunks.size();
	}

	private List<Document> split(KnowledgeRecord knowledgeRecord) {
		KnowledgeSet set = this.knowledgeSetService.get(knowledgeRecord.getSetId());
		String text = RecordContentRenderer.render(set.getContentTemplate(), set.getFields(),
			knowledgeRecord.getValues());
		if (text.isBlank()) {
			return List.of();
		}
		Map<String, Object> metadata = Map.of("recordId", knowledgeRecord.getId(), "setId", set.getId(),
			"templateId", set.getTemplateId());
		List<Document> chunks = TOKEN_TEXT_SPLITTER.split(new Document(text, metadata));
		return numbered(chunks);
	}

	private List<Document> numbered(List<Document> chunks) {
		for (int index = 0; index < chunks.size(); index++) {
			chunks.get(index).getMetadata().put("chunkIndex", index);
		}
		return chunks;
	}

	private void markProcessing(KnowledgeRecord knowledgeRecord) {
		knowledgeRecord.getEmbedding().setStatus(EmbeddingStatus.PROCESSING);
		knowledgeRecord.getEmbedding().setUpdatedAt(Instant.now());
		saveEmbedding(knowledgeRecord);
	}

	private void markDone(KnowledgeRecord knowledgeRecord, int chunkCount) {
		mark(knowledgeRecord, EmbeddingStatus.DONE, chunkCount, null);
	}

	private void markFailed(KnowledgeRecord knowledgeRecord, RuntimeException exception) {
		String error = exception.getMessage() != null ? exception.getMessage() : exception.getClass().getSimpleName();
		mark(knowledgeRecord, EmbeddingStatus.FAILED, 0, error);
	}

	private void mark(KnowledgeRecord knowledgeRecord, EmbeddingStatus status, int chunkCount, String error) {
		RecordEmbedding embedding = knowledgeRecord.getEmbedding();
		embedding.setStatus(status);
		embedding.setChunkCount(chunkCount);
		embedding.setError(error);
		embedding.setUpdatedAt(Instant.now());
		saveEmbedding(knowledgeRecord);
	}

	private void saveEmbedding(KnowledgeRecord knowledgeRecord) {
		this.knowledgeRecordRepository.findAndSetEmbeddingById(knowledgeRecord.getId(), knowledgeRecord.getEmbedding());
	}
}
