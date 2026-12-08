package com.knowrepo.knowledgeset;

public record ContentTemplateResponse(
	String contentTemplate
) {

	static ContentTemplateResponse from(KnowledgeSet set) {
		return new ContentTemplateResponse(set.getContentTemplate());
	}
}
