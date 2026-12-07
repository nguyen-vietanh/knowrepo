package com.knowrepo.knowledgeset;

public record KnowledgeFieldResponse(String key, String label, KnowledgeFieldType type, boolean required) {

	public static KnowledgeFieldResponse from(KnowledgeField field) {
		return new KnowledgeFieldResponse(field.key(), field.label(), field.type(), field.required());
	}
}
