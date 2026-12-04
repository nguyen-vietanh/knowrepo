package com.knowrepo.knowledgetemplate;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A knowledge template.")
public record KnowledgeTemplateResponse(
	@Schema(description = "Template id.", example = "507f1f77bcf86cd799439011")
	String id,
	@Schema(description = "Template name.", example = "Sản phẩm")
	String name,
	@Schema(description = "Template description, if any.", example = "Mô tả")
	String description,
	@Schema(description = "When the template was created.")
	Instant createdAt,
	@Schema(description = "When the template was last updated.")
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
