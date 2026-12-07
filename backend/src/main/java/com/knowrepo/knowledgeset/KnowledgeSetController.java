package com.knowrepo.knowledgeset;

import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.INVALID_BODY;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.INVALID_SORT;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.INVALID_SORT_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.TEMPLATE_NOT_FOUND;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.TEMPLATE_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.UNREADABLE_BODY_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.VALIDATION_FAILED_EXAMPLE;

import java.net.URI;

import org.springdoc.core.annotations.ParameterObject;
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

import com.knowrepo.error.ApiError;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Tag(name = "Knowledge sets", description = "Create, read, update, delete and search knowledge sets of a template.")
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeSetController {

	KnowledgeSetService knowledgeSetService;

	@Operation(
		operationId = "searchKnowledgeSets",
		summary = "Search knowledge sets of a template",
		description = """
			Lists the sets of one template page by page. `q` matches part of the name, ignoring case and \
			Vietnamese accents. Sorting is only allowed by `updatedAt` (`asc` or `desc`). \
			Defaults: `size=20`, `sort=updatedAt,desc`. `size` is capped at 100.""")
	@ApiResponse(responseCode = "200", description = "The requested page of sets.")
	@ApiResponse(
		responseCode = "400",
		description = INVALID_SORT,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "BAD_REQUEST", value = INVALID_SORT_EXAMPLE)))
	@ApiResponse(
		responseCode = "404",
		description = TEMPLATE_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "TEMPLATE_NOT_FOUND", value = TEMPLATE_NOT_FOUND_EXAMPLE)))
	@GetMapping("/api/knowledge-templates/{templateId}/knowledge-sets")
	PagedModel<KnowledgeSetResponse> search(
		@Parameter(description = "Id of the template whose sets are listed.") @PathVariable String templateId,
		@Parameter(description = "Text to find in the set name.", example = "dien thoai")
		@RequestParam(required = false) String q,
		@ParameterObject
		@PageableDefault(size = 20) @SortDefault(sort = "updatedAt", direction = Direction.DESC) Pageable pageable) {
		return new PagedModel<>(this.knowledgeSetService.search(templateId, q, pageable).map(KnowledgeSetResponse::from));
	}

	@Operation(operationId = "getKnowledgeSet", summary = "Get a knowledge set")
	@ApiResponse(responseCode = "200", description = "The set.")
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@GetMapping("/api/knowledge-sets/{id}")
	KnowledgeSetResponse get(@PathVariable String id) {
		return KnowledgeSetResponse.from(this.knowledgeSetService.get(id));
	}

	@Operation(
		operationId = "createKnowledgeSet",
		summary = "Create a knowledge set in a template",
		description = "The new set has no fields and no content template yet.")
	@ApiResponse(
		responseCode = "201",
		description = "The created set.",
		headers = @Header(
			name = "Location",
			description = "URL of the created set.",
			schema = @Schema(type = "string", format = "uri-reference")))
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = VALIDATION_FAILED_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@ApiResponse(
		responseCode = "404",
		description = TEMPLATE_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "TEMPLATE_NOT_FOUND", value = TEMPLATE_NOT_FOUND_EXAMPLE)))
	@PostMapping("/api/knowledge-templates/{templateId}/knowledge-sets")
	ResponseEntity<KnowledgeSetResponse> create(
		@Parameter(description = "Id of the template the set belongs to.") @PathVariable String templateId,
		@Valid @RequestBody KnowledgeSetRequest request) {
		KnowledgeSet created = this.knowledgeSetService.create(templateId, request);
		URI location = URI.create("/api/knowledge-sets/" + created.getId());
		return ResponseEntity.created(location).body(KnowledgeSetResponse.from(created));
	}

	@Operation(
		operationId = "updateKnowledgeSet",
		summary = "Update a knowledge set",
		description = "Changes the name and description only. Fields and content template stay unchanged.")
	@ApiResponse(responseCode = "200", description = "The updated set.")
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = VALIDATION_FAILED_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@PutMapping("/api/knowledge-sets/{id}")
	KnowledgeSetResponse update(@PathVariable String id, @Valid @RequestBody KnowledgeSetRequest request) {
		return KnowledgeSetResponse.from(this.knowledgeSetService.update(id, request));
	}

	@Operation(
		operationId = "deleteKnowledgeSet",
		summary = "Delete a knowledge set",
		description = "Also deletes every record and vector store chunk of the set.")
	@ApiResponse(responseCode = "204", description = "The set and its content are deleted.")
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@DeleteMapping("/api/knowledge-sets/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable String id) {
		this.knowledgeSetService.delete(id);
	}
}
