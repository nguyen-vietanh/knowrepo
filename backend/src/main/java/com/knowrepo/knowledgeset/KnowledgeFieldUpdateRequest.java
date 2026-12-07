package com.knowrepo.knowledgeset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KnowledgeFieldUpdateRequest(
	@NotBlank @Size(max = 100) String label,
	@NotNull KnowledgeFieldType type,
	Boolean required
) {

	public KnowledgeField toField(String key) {
		return new KnowledgeField(key, this.label, this.type, Boolean.TRUE.equals(this.required));
	}
}
