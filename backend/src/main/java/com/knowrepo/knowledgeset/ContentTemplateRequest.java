package com.knowrepo.knowledgeset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContentTemplateRequest(
	@NotBlank @Size(max = 10000) String contentTemplate
) {}
