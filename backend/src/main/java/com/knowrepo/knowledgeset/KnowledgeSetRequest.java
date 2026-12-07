package com.knowrepo.knowledgeset;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Name and description of a knowledge set to create or update.")
public record KnowledgeSetRequest(
	@Schema(description = "Set name. Duplicate names are allowed.", example = "Điện thoại")
	@NotBlank @Size(max = 100) String name,
	@Schema(description = "Optional description of the set.", example = "Mô tả")
	@Size(max = 1000) String description
) {}
