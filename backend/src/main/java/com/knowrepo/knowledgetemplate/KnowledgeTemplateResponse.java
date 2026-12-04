package com.knowrepo.knowledgetemplate;

import java.time.Instant;

public record KnowledgeTemplateResponse(
		String id,
		String name,
		String description,
		Instant createdAt,
		Instant updatedAt
) {
	static KnowledgeTemplateResponse from(KnowledgeTemplate template) {
		return new KnowledgeTemplateResponse(
			template.getId(),
			template.getName(),
			template.getDescription(),
			template.getCreatedAt(),
			template.getUpdatedAt()
        );
	}
}