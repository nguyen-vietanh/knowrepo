package com.knowrepo.knowledgerecord;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.knowrepo.knowledgerecord.embedding.RecordEmbeddingResponse;
import com.knowrepo.knowledgeset.field.KnowledgeField;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A knowledge record.")
public record KnowledgeRecordResponse(
	@Schema(description = "Record id.", example = "507f1f77bcf86cd799439013", requiredMode = Schema.RequiredMode.REQUIRED)
	String id,
	@Schema(description = "Id of the set the record belongs to.", example = "507f1f77bcf86cd799439012",
		requiredMode = Schema.RequiredMode.REQUIRED)
	String setId,
	@Schema(description = "Values keyed by field key, in the order of the set's fields. "
		+ "Optional fields without a value are absent. Dates are `YYYY-MM-DD`.",
		example = "{\"name\": \"Phone X\", \"price\": 12000000, \"inStock\": true, \"releasedOn\": \"2026-09-15\"}",
		requiredMode = Schema.RequiredMode.REQUIRED)
	Map<String, Object> values,
	@Schema(description = "Embedding state.", requiredMode = Schema.RequiredMode.REQUIRED)
	RecordEmbeddingResponse embedding,
	@Schema(description = "When the record was created.", requiredMode = Schema.RequiredMode.REQUIRED)
	Instant createdAt,
	@Schema(description = "When the record was last updated.", requiredMode = Schema.RequiredMode.REQUIRED)
	Instant updatedAt
) {
	static KnowledgeRecordResponse from(KnowledgeRecord knowledgeRecord, List<KnowledgeField> fields) {
		return new KnowledgeRecordResponse(
			knowledgeRecord.getId(),
			knowledgeRecord.getSetId(),
			RecordValues.toResponse(fields, knowledgeRecord.getValues()),
			RecordEmbeddingResponse.from(knowledgeRecord.getEmbedding()),
			knowledgeRecord.getCreatedAt(),
			knowledgeRecord.getUpdatedAt()
		);
	}
}
