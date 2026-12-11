package com.knowrepo.knowledgeset.field;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "A field to add to the schema of a knowledge set.")
public record KnowledgeFieldCreateRequest(
	@Schema(
		description = "Unique, case-sensitive key of the field. Letters, digits and `_`, not starting with a digit. "
			+ "Cannot be changed later.",
		example = "price")
	@NotBlank @Pattern(regexp = "^[A-Za-z_][A-Za-z0-9_]*$") @Size(max = 50) String key,
	@Schema(description = "Display name of the field. Duplicates are allowed.", example = "Giá (VNĐ)")
	@NotBlank @Size(max = 100) String label,
	@Schema(description = "Type of the field values.", example = "NUMBER")
	@NotNull KnowledgeFieldType type,
	@Schema(description = "Whether every record must have a value. Defaults to `false`.", example = "true")
	Boolean required
) {

	public KnowledgeField toField() {
		return new KnowledgeField(this.key, this.label, this.type, Boolean.TRUE.equals(this.required));
	}
}
