package com.knowrepo.knowledgeset;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A knowledge set.")
public record KnowledgeSetResponse(
	@Schema(description = "Set id.", example = "507f1f77bcf86cd799439012", requiredMode = Schema.RequiredMode.REQUIRED)
	String id,
	@Schema(description = "Id of the template the set belongs to.", example = "507f1f77bcf86cd799439011",
		requiredMode = Schema.RequiredMode.REQUIRED)
	String templateId,
	@Schema(description = "Set name.", example = "Điện thoại", requiredMode = Schema.RequiredMode.REQUIRED)
	String name,
	@Schema(description = "Set description, if any.", example = "Mô tả")
	String description,
	@Schema(description = "When the set was created.", requiredMode = Schema.RequiredMode.REQUIRED)
	Instant createdAt,
	@Schema(description = "When the set was last updated.", requiredMode = Schema.RequiredMode.REQUIRED)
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
