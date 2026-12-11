package com.knowrepo.knowledgeset.field;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A field of a knowledge set.")
public record KnowledgeFieldResponse(
	@Schema(description = "Unique, case-sensitive key of the field.", example = "price",
		requiredMode = Schema.RequiredMode.REQUIRED)
	String key,
	@Schema(description = "Display name of the field.", example = "Giá (VNĐ)", requiredMode = Schema.RequiredMode.REQUIRED)
	String label,
	@Schema(description = "Type of the field values.", example = "NUMBER", requiredMode = Schema.RequiredMode.REQUIRED)
	KnowledgeFieldType type,
	@Schema(description = "Whether every record must have a value.", example = "true",
		requiredMode = Schema.RequiredMode.REQUIRED)
	boolean required
) {

	public static KnowledgeFieldResponse from(KnowledgeField field) {
		return new KnowledgeFieldResponse(field.key(), field.label(), field.type(), field.required());
	}
}
