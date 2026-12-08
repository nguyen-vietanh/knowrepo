package com.knowrepo.knowledgeset;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequestMapping("/api/knowledge-sets/{setId}/content-template")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ContentTemplateController {

	ContentTemplateService contentTemplateService;

	@GetMapping
	ContentTemplateResponse get(@PathVariable String setId) {
		return this.contentTemplateService.get(setId);
	}

	@PutMapping
	ContentTemplateResponse update(@PathVariable String setId, @Valid @RequestBody ContentTemplateRequest request) {
		return this.contentTemplateService.update(setId, request);
	}
}
