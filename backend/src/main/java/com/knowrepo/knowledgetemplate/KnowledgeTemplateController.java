package com.knowrepo.knowledgetemplate;

import static com.knowrepo.knowledgetemplate.KnowledgeTemplateApiDocs.INVALID_BODY;
import static com.knowrepo.knowledgetemplate.KnowledgeTemplateApiDocs.INVALID_SORT;
import static com.knowrepo.knowledgetemplate.KnowledgeTemplateApiDocs.INVALID_SORT_EXAMPLE;
import static com.knowrepo.knowledgetemplate.KnowledgeTemplateApiDocs.NOT_FOUND;
import static com.knowrepo.knowledgetemplate.KnowledgeTemplateApiDocs.NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgetemplate.KnowledgeTemplateApiDocs.UNREADABLE_BODY_EXAMPLE;
import static com.knowrepo.knowledgetemplate.KnowledgeTemplateApiDocs.VALIDATION_FAILED_EXAMPLE;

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
import org.springframework.web.bind.annotation.RequestMapping;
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

@Tag(name = "Knowledge templates", description = "Create, read, update, delete and search knowledge templates.")
@RestController
@RequestMapping("/api/knowledge-templates")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeTemplateController {

	KnowledgeTemplateService knowledgeTemplateService;

	@Operation(
		operationId = "searchKnowledgeTemplates",
		summary = "Search knowledge templates",
		description = """
			Lists templates page by page. `q` matches part of the name, ignoring case and Vietnamese accents. \
			Sorting is only allowed by `updatedAt` (`asc` or `desc`). \
			Defaults: `size=20`, `sort=updatedAt,desc`. `size` is capped at 100.""")
	@ApiResponse(responseCode = "200", description = "The requested page of templates.")
	@ApiResponse(
		responseCode = "400",
		description = INVALID_SORT,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "BAD_REQUEST", value = INVALID_SORT_EXAMPLE)))
	@GetMapping
	PagedModel<KnowledgeTemplateResponse> search(
		@Parameter(description = "Text to find in the template name.", example = "san pham")
		@RequestParam(required = false) String q,
		@ParameterObject
		@PageableDefault(size = 20) @SortDefault(sort = "updatedAt", direction = Direction.DESC) Pageable pageable) {
		return new PagedModel<>(this.knowledgeTemplateService.search(q, pageable).map(KnowledgeTemplateResponse::from));
	}

	@Operation(operationId = "getKnowledgeTemplate", summary = "Get a knowledge template")
	@ApiResponse(responseCode = "200", description = "The template.")
	@ApiResponse(
		responseCode = "404",
		description = NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "TEMPLATE_NOT_FOUND", value = NOT_FOUND_EXAMPLE)))
	@GetMapping("/{id}")
	KnowledgeTemplateResponse get(@PathVariable String id) {
		return KnowledgeTemplateResponse.from(this.knowledgeTemplateService.get(id));
	}

	@Operation(operationId = "createKnowledgeTemplate", summary = "Create a knowledge template")
	@ApiResponse(
		responseCode = "201",
		description = "The created template.",
		headers = @Header(
			name = "Location",
			description = "URL of the created template.",
			schema = @Schema(type = "string", format = "uri-reference")))
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = VALIDATION_FAILED_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@PostMapping
	ResponseEntity<KnowledgeTemplateResponse> create(@Valid @RequestBody KnowledgeTemplateRequest request) {
		KnowledgeTemplate created = this.knowledgeTemplateService.create(request);
		URI location = URI.create("/api/knowledge-templates/" + created.getId());
		return ResponseEntity.created(location).body(KnowledgeTemplateResponse.from(created));
	}

	@Operation(operationId = "updateKnowledgeTemplate", summary = "Update a knowledge template")
	@ApiResponse(responseCode = "200", description = "The updated template.")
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
		description = NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "TEMPLATE_NOT_FOUND", value = NOT_FOUND_EXAMPLE)))
	@PutMapping("/{id}")
	KnowledgeTemplateResponse update(@PathVariable String id, @Valid @RequestBody KnowledgeTemplateRequest request) {
		return KnowledgeTemplateResponse.from(this.knowledgeTemplateService.update(id, request));
	}

	@Operation(
		operationId = "deleteKnowledgeTemplate",
		summary = "Delete a knowledge template",
		description = "Also deletes every set, record and vector store chunk of the template.")
	@ApiResponse(responseCode = "204", description = "The template and its content are deleted.")
	@ApiResponse(
		responseCode = "404",
		description = NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "TEMPLATE_NOT_FOUND", value = NOT_FOUND_EXAMPLE)))
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable String id) {
		this.knowledgeTemplateService.delete(id);
	}
}
