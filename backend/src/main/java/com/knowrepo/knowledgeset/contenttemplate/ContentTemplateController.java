package com.knowrepo.knowledgeset.contenttemplate;

import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.INVALID_BODY;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.UNREADABLE_BODY_EXAMPLE;
import static com.knowrepo.knowledgeset.contenttemplate.ContentTemplateApiDocs.UNKNOWN_PLACEHOLDER_EXAMPLE;
import static com.knowrepo.knowledgeset.contenttemplate.ContentTemplateApiDocs.UPDATE_DESCRIPTION;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.knowrepo.error.ApiError;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Tag(name = "Knowledge set content template", description = "Define the content template of a knowledge set.")
@RestController
@RequestMapping("/api/knowledge-sets/{setId}/content-template")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ContentTemplateController {

	ContentTemplateService contentTemplateService;

	@Operation(operationId = "getContentTemplate", summary = "Get the content template of a knowledge set")
	@ApiResponse(responseCode = "200", description = "The content template, `null` if the set has none yet.")
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@GetMapping
	ContentTemplateResponse get(@Parameter(description = "Id of the set.") @PathVariable String setId) {
		return this.contentTemplateService.get(setId);
	}

	@Operation(
		operationId = "updateContentTemplate",
		summary = "Replace the content template of a knowledge set",
		description = UPDATE_DESCRIPTION)
	@ApiResponse(responseCode = "200", description = "The saved content template.")
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = UNKNOWN_PLACEHOLDER_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@PutMapping
	ContentTemplateResponse update(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Valid @RequestBody ContentTemplateRequest request) {
		return this.contentTemplateService.update(setId, request);
	}
}
