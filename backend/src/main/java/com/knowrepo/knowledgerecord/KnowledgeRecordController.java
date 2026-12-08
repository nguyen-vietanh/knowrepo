package com.knowrepo.knowledgerecord;

import static com.knowrepo.knowledgerecord.KnowledgeRecordApiDocs.INVALID_PAGE;
import static com.knowrepo.knowledgerecord.KnowledgeRecordApiDocs.INVALID_PAGE_EXAMPLE;
import static com.knowrepo.knowledgerecord.KnowledgeRecordApiDocs.INVALID_VALUES_EXAMPLE;
import static com.knowrepo.knowledgerecord.KnowledgeRecordApiDocs.RECORD_NOT_FOUND;
import static com.knowrepo.knowledgerecord.KnowledgeRecordApiDocs.RECORD_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgerecord.KnowledgeRecordApiDocs.VALUES_RULES;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.INVALID_BODY;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.UNREADABLE_BODY_EXAMPLE;

import java.net.URI;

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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Tag(name = "Knowledge records", description = "Enter the data (records) of a knowledge set.")
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeRecordController {

	KnowledgeRecordService knowledgeRecordService;

	@Operation(
		operationId = "listKnowledgeRecords",
		summary = "List the records of a knowledge set",
		description = """
			Returns records newest first, `size` at a time (default 20, at most 100). \
			To load more, pass the `nextCursor` of the last page as `after`; \
			`nextCursor` is `null` when there are no more records.""")
	@ApiResponse(responseCode = "200", description = "One page of records.")
	@ApiResponse(
		responseCode = "400",
		description = INVALID_PAGE,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "BAD_REQUEST", value = INVALID_PAGE_EXAMPLE)))
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@GetMapping("/api/knowledge-sets/{setId}/records")
	KnowledgeRecordPageResponse list(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Parameter(description = "`nextCursor` of the previous page; omit for the first page.")
		@RequestParam(required = false) String after,
		@Parameter(description = "Number of records per page, 1–100.")
		@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return this.knowledgeRecordService.list(setId, after, size);
	}

	@Operation(operationId = "getKnowledgeRecord", summary = "Get a knowledge record")
	@ApiResponse(responseCode = "200", description = "The record.")
	@ApiResponse(
		responseCode = "404",
		description = RECORD_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "RECORD_NOT_FOUND", value = RECORD_NOT_FOUND_EXAMPLE)))
	@GetMapping("/api/knowledge-records/{id}")
	KnowledgeRecordResponse get(@Parameter(description = "Id of the record.") @PathVariable String id) {
		return this.knowledgeRecordService.get(id);
	}

	@Operation(
		operationId = "createKnowledgeRecord",
		summary = "Add a record to a knowledge set",
		description = "The record is saved with embedding status `PENDING`. " + VALUES_RULES)
	@ApiResponse(
		responseCode = "201",
		description = "The created record.",
		headers = @Header(
			name = "Location",
			description = "URL of the created record.",
			schema = @Schema(type = "string", format = "uri-reference")))
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = INVALID_VALUES_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@PostMapping("/api/knowledge-sets/{setId}/records")
	ResponseEntity<KnowledgeRecordResponse> create(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Valid @RequestBody KnowledgeRecordRequest request) {
		KnowledgeRecordResponse created = this.knowledgeRecordService.create(setId, request);
		return ResponseEntity.created(URI.create("/api/knowledge-records/" + created.id())).body(created);
	}

	@Operation(
		operationId = "updateKnowledgeRecord",
		summary = "Update a knowledge record",
		description = """
			Replaces all values: fields not sent are removed. The embedding status goes back to `PENDING`. \
			""" + VALUES_RULES)
	@ApiResponse(responseCode = "200", description = "The updated record.")
	@ApiResponse(
		responseCode = "400",
		description = INVALID_BODY,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = {
				@ExampleObject(name = "VALIDATION_FAILED", value = INVALID_VALUES_EXAMPLE),
				@ExampleObject(name = "BAD_REQUEST", value = UNREADABLE_BODY_EXAMPLE) }))
	@ApiResponse(
		responseCode = "404",
		description = RECORD_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "RECORD_NOT_FOUND", value = RECORD_NOT_FOUND_EXAMPLE)))
	@PutMapping("/api/knowledge-records/{id}")
	KnowledgeRecordResponse update(
		@Parameter(description = "Id of the record.") @PathVariable String id,
		@Valid @RequestBody KnowledgeRecordRequest request) {
		return this.knowledgeRecordService.update(id, request);
	}

	@Operation(
		operationId = "deleteKnowledgeRecord",
		summary = "Delete a knowledge record",
		description = "Also deletes the record's embedded chunks.")
	@ApiResponse(responseCode = "204", description = "The record is deleted.")
	@ApiResponse(
		responseCode = "404",
		description = RECORD_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "RECORD_NOT_FOUND", value = RECORD_NOT_FOUND_EXAMPLE)))
	@DeleteMapping("/api/knowledge-records/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@Parameter(description = "Id of the record.") @PathVariable String id) {
		this.knowledgeRecordService.delete(id);
	}
}
