package com.knowrepo.knowledgerecord;

import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Values of a knowledge record.")
public record KnowledgeRecordRequest(
	@Schema(description = "Values keyed by field key, checked against the fields of the set.",
		example = "{\"name\": \"Phone X\", \"price\": 12000000, \"inStock\": true, \"releasedOn\": \"2026-09-15\"}",
		requiredMode = Schema.RequiredMode.REQUIRED)
	@NotNull
	Map<String, Object> values
) {
}
