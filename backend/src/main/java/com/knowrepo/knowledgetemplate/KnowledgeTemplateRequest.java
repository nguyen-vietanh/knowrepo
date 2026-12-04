package com.knowrepo.knowledgetemplate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Content of a knowledge template to create or update.")
public record KnowledgeTemplateRequest(
	@Schema(description = "Template name. Duplicate names are allowed.", example = "Sản phẩm")
	@NotBlank @Size(max = 100) String name,
	@Schema(description = "Optional description of the template.", example = "Mô tả")
	@Size(max = 1000) String description
) {}
