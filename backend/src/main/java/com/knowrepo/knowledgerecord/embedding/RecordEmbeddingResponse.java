package com.knowrepo.knowledgerecord.embedding;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Embedding state of a knowledge record.")
public record RecordEmbeddingResponse(
	@Schema(description = "Embedding status.", example = "PENDING", requiredMode = Schema.RequiredMode.REQUIRED)
	EmbeddingStatus status,
	@Schema(description = "Why the last embedding failed; `null` unless the status is `FAILED`.",
		requiredMode = Schema.RequiredMode.REQUIRED, nullable = true)
	String error
) {
	public static RecordEmbeddingResponse from(RecordEmbedding embedding) {
		return new RecordEmbeddingResponse(embedding.getStatus(), embedding.getError());
	}
}
