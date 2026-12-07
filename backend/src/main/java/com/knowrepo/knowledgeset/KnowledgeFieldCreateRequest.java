package com.knowrepo.knowledgeset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record KnowledgeFieldCreateRequest(
	@NotBlank @Pattern(regexp = "^[A-Za-z_][A-Za-z0-9_]*$") @Size(max = 50) String key,
	@NotBlank @Size(max = 100) String label,
	@NotNull KnowledgeFieldType type,
	Boolean required
) {

	public KnowledgeField toField() {
		return new KnowledgeField(this.key, this.label, this.type, Boolean.TRUE.equals(this.required));
	}
}
