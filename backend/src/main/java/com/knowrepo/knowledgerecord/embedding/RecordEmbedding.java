package com.knowrepo.knowledgerecord.embedding;

import java.time.Instant;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RecordEmbedding {

	EmbeddingStatus status = EmbeddingStatus.PENDING;
	int chunkCount;
	String error;
	Instant updatedAt;
}
