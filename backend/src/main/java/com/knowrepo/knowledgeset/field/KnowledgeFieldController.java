package com.knowrepo.knowledgeset.field;

import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.INVALID_BODY;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.UNREADABLE_BODY_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.ADD_REQUIRED_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.CHANGE_TYPE_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.CREATE_CONFLICT;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.DELETE_CONFLICT;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.DELETE_FIELD_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.FIELD_IN_TEMPLATE_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.FIELD_KEY_TAKEN_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.FIELD_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.INVALID_KEY_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.LABEL_REQUIRED_EXAMPLE;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.SET_OR_FIELD_NOT_FOUND;
import static com.knowrepo.knowledgeset.field.KnowledgeFieldApiDocs.UPDATE_CONFLICT;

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

@Tag(name = "Knowledge fields", description = "Define the fields (schema) of a knowledge set.")
@RestController
@RequestMapping("/api/knowledge-sets/{setId}/fields")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeFieldController {

	KnowledgeFieldService knowledgeFieldService;

	@Operation(
		operationId = "listKnowledgeFields",
		summary = "List the fields of a knowledge set",
		description = "Returns every field in schema order. Not paginated.")
	@ApiResponse(responseCode = "200", description = "The fields of the set.")
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@GetMapping
	List<KnowledgeFieldResponse> list(@Parameter(description = "Id of the set.") @PathVariable String setId) {
		return this.knowledgeFieldService.list(setId).stream().map(KnowledgeFieldResponse::from).toList();
	}

	@Operation(operationId = "getKnowledgeField", summary = "Get a field of a knowledge set")
	@ApiResponse(responseCode = "200", description = "The field.")
	@ApiResponse(
		responseCode = "404",
		description = SET_OR_FIELD_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE),
				@ExampleObject(name = "FIELD_NOT_FOUND", value = FIELD_NOT_FOUND_EXAMPLE) }))
	@GetMapping("/{key}")
	KnowledgeFieldResponse get(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Parameter(description = "Key of the field, case-sensitive.") @PathVariable String key) {
		return KnowledgeFieldResponse.from(this.knowledgeFieldService.get(setId, key));
	}

	@Operation(
		operationId = "createKnowledgeField",
		summary = "Add a field to a knowledge set",
		description = """
			Appends the field at the end of the schema. The key cannot be changed later. \
			When the set already has records, only optional fields (`required: false`) can be added.""")
	@ApiResponse(
		responseCode = "201",
		description = "The created field.",
		headers = @Header(
			name = "Location",
			description = "URL of the created field.",
			schema = @Schema(type = "string", format = "uri-reference")))
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = INVALID_KEY_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@ApiResponse(
		responseCode = "409",
		description = CREATE_CONFLICT,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "FIELD_KEY_TAKEN", value = FIELD_KEY_TAKEN_EXAMPLE),
				@ExampleObject(name = "SET_HAS_RECORDS", value = ADD_REQUIRED_EXAMPLE) }))
	@PostMapping
	ResponseEntity<KnowledgeFieldResponse> create(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Valid @RequestBody KnowledgeFieldCreateRequest request) {
		KnowledgeField created = this.knowledgeFieldService.create(setId, request);
		URI location = URI.create("/api/knowledge-sets/" + setId + "/fields/" + created.key());
		return ResponseEntity.created(location).body(KnowledgeFieldResponse.from(created));
	}

	@Operation(
		operationId = "updateKnowledgeField",
		summary = "Update a field of a knowledge set",
		description = """
			Replaces the label, type and required flag; the key and position stay the same. \
			A missing `required` means `false`. When the set already has records, the type cannot change \
			and the field cannot become required; the label can always change.""")
	@ApiResponse(responseCode = "200", description = "The updated field.")
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = LABEL_REQUIRED_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@ApiResponse(
		responseCode = "404",
		description = SET_OR_FIELD_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE),
				@ExampleObject(name = "FIELD_NOT_FOUND", value = FIELD_NOT_FOUND_EXAMPLE) }))
	@ApiResponse(
		responseCode = "409",
		description = UPDATE_CONFLICT,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_HAS_RECORDS", value = CHANGE_TYPE_EXAMPLE)))
	@PutMapping("/{key}")
	KnowledgeFieldResponse update(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Parameter(description = "Key of the field, case-sensitive.") @PathVariable String key,
		@Valid @RequestBody KnowledgeFieldUpdateRequest request) {
		return KnowledgeFieldResponse.from(this.knowledgeFieldService.update(setId, key, request));
	}

	@Operation(
		operationId = "deleteKnowledgeField",
		summary = "Delete a field of a knowledge set",
		description = "Only allowed while the content template does not use the field and the set has no records.")
	@ApiResponse(responseCode = "204", description = "The field is deleted.")
	@ApiResponse(
		responseCode = "404",
		description = SET_OR_FIELD_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE),
				@ExampleObject(name = "FIELD_NOT_FOUND", value = FIELD_NOT_FOUND_EXAMPLE) }))
	@ApiResponse(
		responseCode = "409",
		description = DELETE_CONFLICT,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "FIELD_IN_TEMPLATE", value = FIELD_IN_TEMPLATE_EXAMPLE),
				@ExampleObject(name = "SET_HAS_RECORDS", value = DELETE_FIELD_EXAMPLE) }))
	@DeleteMapping("/{key}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Parameter(description = "Key of the field, case-sensitive.") @PathVariable String key) {
		this.knowledgeFieldService.delete(setId, key);
	}
}
