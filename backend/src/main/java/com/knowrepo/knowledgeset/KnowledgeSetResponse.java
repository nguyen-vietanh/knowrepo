package com.knowrepo.knowledgeset;

import java.time.Instant;

public record KnowledgeSetResponse(
	String id,
	String templateId,
	String name,
	String description,
	Instant createdAt,
	Instant updatedAt
) {
	static KnowledgeSetResponse from(KnowledgeSet set) {
		return new KnowledgeSetResponse(
			set.getId(),
			set.getTemplateId(),
			set.getName(),
			set.getDescription(),
			set.getCreatedAt(),
			set.getUpdatedAt()
		);
	}
}
