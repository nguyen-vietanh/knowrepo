package com.knowrepo.knowledgetemplate;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequestMapping("/api/knowledge-templates")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeTemplateController {

	KnowledgeTemplateService knowledgeTemplateService;

	@GetMapping
	PagedModel<KnowledgeTemplateResponse> search(
			@RequestParam(required = false) String q,
			@PageableDefault(size = 20) @SortDefault(sort = "updatedAt", direction = Direction.DESC) Pageable pageable) {
		return new PagedModel<>(this.knowledgeTemplateService.search(q, pageable).map(KnowledgeTemplateResponse::from));
	}

	@GetMapping("/{id}")
	KnowledgeTemplateResponse get(@PathVariable String id) {
		return KnowledgeTemplateResponse.from(this.knowledgeTemplateService.get(id));
	}

	@PostMapping
	ResponseEntity<KnowledgeTemplateResponse> create(@Valid @RequestBody KnowledgeTemplateRequest request) {
		KnowledgeTemplate created = this.knowledgeTemplateService.create(request);
		URI location = URI.create("/api/knowledge-templates/" + created.getId());
		return ResponseEntity.created(location).body(KnowledgeTemplateResponse.from(created));
	}

	@PutMapping("/{id}")
	KnowledgeTemplateResponse update(@PathVariable String id, @Valid @RequestBody KnowledgeTemplateRequest request) {
		return KnowledgeTemplateResponse.from(this.knowledgeTemplateService.update(id, request));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable String id) {
		this.knowledgeTemplateService.delete(id);
	}
}
