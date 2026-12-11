package com.knowrepo.knowledgeset.contenttemplate;

import com.knowrepo.knowledgeset.KnowledgeSet;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Content template of a knowledge set.")
public record ContentTemplateResponse(
	@Schema(description = "Template text with `{{key}}` placeholders; `null` when the set has no template yet.",
		example = "Sản phẩm {{name}} có giá {{price}} đồng.",
		requiredMode = Schema.RequiredMode.REQUIRED, nullable = true)
	String contentTemplate
) {

	static ContentTemplateResponse from(KnowledgeSet set) {
		return new ContentTemplateResponse(set.getContentTemplate());
	}
}
