package com.knowrepo.knowledgerecord;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "One page of knowledge records, newest first.")
public record KnowledgeRecordPageResponse(
	@Schema(description = "Records of the page.", requiredMode = Schema.RequiredMode.REQUIRED)
	List<KnowledgeRecordResponse> items,
	@Schema(description = "Pass as `after` to get the next page; `null` when there are no more records.",
		example = "507f1f77bcf86cd799439013", requiredMode = Schema.RequiredMode.REQUIRED, nullable = true)
	String nextCursor
) {
}
