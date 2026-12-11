package com.knowrepo.knowledgeset.field;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "New label, type and required flag of a field.")
public record KnowledgeFieldUpdateRequest(
	@Schema(description = "Display name of the field. Duplicates are allowed.", example = "Giá bán")
	@NotBlank @Size(max = 100) String label,
	@Schema(description = "Type of the field values.", example = "NUMBER")
	@NotNull KnowledgeFieldType type,
	@Schema(description = "Whether every record must have a value. Missing means `false`.", example = "false")
	Boolean required
) {

	public KnowledgeField toField(String key) {
		return new KnowledgeField(key, this.label, this.type, Boolean.TRUE.equals(this.required));
	}
}
