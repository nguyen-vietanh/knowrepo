package com.knowrepo.knowledgeset;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequestMapping("/api/knowledge-sets/{setId}/fields")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeFieldController {

	KnowledgeFieldService knowledgeFieldService;

	@GetMapping
	List<KnowledgeFieldResponse> list(@PathVariable String setId) {
		return this.knowledgeFieldService.list(setId).stream().map(KnowledgeFieldResponse::from).toList();
	}

	@GetMapping("/{key}")
	KnowledgeFieldResponse get(@PathVariable String setId, @PathVariable String key) {
		return KnowledgeFieldResponse.from(this.knowledgeFieldService.get(setId, key));
	}

	@PostMapping
	ResponseEntity<KnowledgeFieldResponse> create(
		@PathVariable String setId,
		@Valid @RequestBody KnowledgeFieldCreateRequest request) {
		KnowledgeField created = this.knowledgeFieldService.create(setId, request);
		URI location = URI.create("/api/knowledge-sets/" + setId + "/fields/" + created.key());
		return ResponseEntity.created(location).body(KnowledgeFieldResponse.from(created));
	}

	@PutMapping("/{key}")
	KnowledgeFieldResponse update(
		@PathVariable String setId,
		@PathVariable String key,
		@Valid @RequestBody KnowledgeFieldUpdateRequest request) {
		return KnowledgeFieldResponse.from(this.knowledgeFieldService.update(setId, key, request));
	}

	@DeleteMapping("/{key}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable String setId, @PathVariable String key) {
		this.knowledgeFieldService.delete(setId, key);
	}
}
