package com.knowrepo.knowledgeset.contenttemplate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "New content template of a knowledge set.")
public record ContentTemplateRequest(
	@Schema(description = "Template text with `{{key}}` placeholders for field values.",
		example = "Sản phẩm {{name}} có giá {{price}} đồng.")
	@NotBlank @Size(max = 10000) String contentTemplate
) {}
