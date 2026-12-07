package com.knowrepo.knowledgeset;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeSetController {

	KnowledgeSetService knowledgeSetService;

	@GetMapping("/api/knowledge-templates/{templateId}/knowledge-sets")
	PagedModel<KnowledgeSetResponse> search(
		@PathVariable String templateId,
		@RequestParam(required = false) String q,
		@PageableDefault(size = 20) @SortDefault(sort = "updatedAt", direction = Direction.DESC) Pageable pageable) {
		return new PagedModel<>(this.knowledgeSetService.search(templateId, q, pageable).map(KnowledgeSetResponse::from));
	}

	@GetMapping("/api/knowledge-sets/{id}")
	KnowledgeSetResponse get(@PathVariable String id) {
		return KnowledgeSetResponse.from(this.knowledgeSetService.get(id));
	}

	@PostMapping("/api/knowledge-templates/{templateId}/knowledge-sets")
	ResponseEntity<KnowledgeSetResponse> create(
		@PathVariable String templateId,
		@Valid @RequestBody KnowledgeSetRequest request) {
		KnowledgeSet created = this.knowledgeSetService.create(templateId, request);
		URI location = URI.create("/api/knowledge-sets/" + created.getId());
		return ResponseEntity.created(location).body(KnowledgeSetResponse.from(created));
	}

	@PutMapping("/api/knowledge-sets/{id}")
	KnowledgeSetResponse update(@PathVariable String id, @Valid @RequestBody KnowledgeSetRequest request) {
		return KnowledgeSetResponse.from(this.knowledgeSetService.update(id, request));
	}

	@DeleteMapping("/api/knowledge-sets/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable String id) {
		this.knowledgeSetService.delete(id);
	}
}
