package com.knowrepo.knowledgetemplate;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/knowledge-templates")
@RequiredArgsConstructor
public class KnowledgeTemplateController {

	private final KnowledgeTemplateService service;

	@GetMapping("/{id}")
	KnowledgeTemplateResponse get(@PathVariable String id) {
		return KnowledgeTemplateResponse.from(service.get(id));
	}

	@PostMapping
	ResponseEntity<KnowledgeTemplateResponse> create(@Valid @RequestBody KnowledgeTemplateRequest request) {
		KnowledgeTemplate created = service.create(request);
		URI location = URI.create("/api/knowledge-templates/" + created.getId());
		return ResponseEntity.created(location).body(KnowledgeTemplateResponse.from(created));
	}

	@PutMapping("/{id}")
	KnowledgeTemplateResponse update(@PathVariable String id, @Valid @RequestBody KnowledgeTemplateRequest request) {
		return KnowledgeTemplateResponse.from(service.update(id, request));
	}
}