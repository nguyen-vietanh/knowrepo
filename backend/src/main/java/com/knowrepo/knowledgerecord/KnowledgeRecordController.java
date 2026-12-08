package com.knowrepo.knowledgerecord;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeRecordController {

	KnowledgeRecordService knowledgeRecordService;

	@GetMapping("/api/knowledge-records/{id}")
	KnowledgeRecordResponse get(@PathVariable String id) {
		return this.knowledgeRecordService.get(id);
	}

	@PostMapping("/api/knowledge-sets/{setId}/records")
	ResponseEntity<KnowledgeRecordResponse> create(
		@PathVariable String setId,
		@Valid @RequestBody KnowledgeRecordRequest request) {
		KnowledgeRecordResponse created = this.knowledgeRecordService.create(setId, request);
		return ResponseEntity.created(URI.create("/api/knowledge-records/" + created.id())).body(created);
	}

	@PutMapping("/api/knowledge-records/{id}")
	KnowledgeRecordResponse update(@PathVariable String id, @Valid @RequestBody KnowledgeRecordRequest request) {
		return this.knowledgeRecordService.update(id, request);
	}

	@DeleteMapping("/api/knowledge-records/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable String id) {
		this.knowledgeRecordService.delete(id);
	}
}
