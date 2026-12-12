package com.knowrepo.knowledgerecord.recordimport;

import static com.knowrepo.knowledgerecord.recordimport.RecordImportApiDocs.FILE_TOO_LARGE;
import static com.knowrepo.knowledgerecord.recordimport.RecordImportApiDocs.IMPORT_NOT_FOUND;
import static com.knowrepo.knowledgerecord.recordimport.RecordImportApiDocs.IMPORT_NOT_FOUND_EXAMPLE;
import static com.knowrepo.knowledgerecord.recordimport.RecordImportApiDocs.IMPORT_RULES;
import static com.knowrepo.knowledgerecord.recordimport.RecordImportApiDocs.MISSING_FILE;
import static com.knowrepo.knowledgerecord.recordimport.RecordImportApiDocs.MISSING_FILE_EXAMPLE;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND;
import static com.knowrepo.knowledgeset.KnowledgeSetApiDocs.SET_NOT_FOUND_EXAMPLE;

import java.net.URI;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.knowrepo.error.ApiError;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Tag(name = "Record imports", description = "Add many records to a knowledge set from a CSV file.")
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordImportController {

	RecordImportService recordImportService;

	@Operation(
		operationId = "importKnowledgeRecords",
		summary = "Import records into a knowledge set from a CSV file",
		description = IMPORT_RULES)
	@ApiResponse(
		responseCode = "202",
		description = "The import, `PENDING`.",
		headers = @Header(
			name = "Location",
			description = "URL of the import.",
			schema = @Schema(type = "string", format = "uri-reference")))
	@ApiResponse(
		responseCode = "400",
		description = MISSING_FILE,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "BAD_REQUEST", value = MISSING_FILE_EXAMPLE)))
	@ApiResponse(
		responseCode = "404",
		description = SET_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "SET_NOT_FOUND", value = SET_NOT_FOUND_EXAMPLE)))
	@ApiResponse(responseCode = "413", description = FILE_TOO_LARGE, content = @Content)
	@PostMapping(value = "/api/knowledge-sets/{setId}/records/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	ResponseEntity<RecordImportResponse> importRecords(
		@Parameter(description = "Id of the set.") @PathVariable String setId,
		@Parameter(description = "The CSV file.") @RequestPart("file") MultipartFile file) {
		RecordImportResponse started = this.recordImportService.start(setId, file);
		return ResponseEntity.accepted().location(URI.create("/api/record-imports/" + started.id())).body(started);
	}

	@Operation(operationId = "getRecordImport", summary = "Get a record import")
	@ApiResponse(responseCode = "200", description = "The import.")
	@ApiResponse(
		responseCode = "404",
		description = IMPORT_NOT_FOUND,
		content = @Content(
			schema = @Schema(implementation = ApiError.class),
			examples = @ExampleObject(name = "IMPORT_NOT_FOUND", value = IMPORT_NOT_FOUND_EXAMPLE)))
	@GetMapping("/api/record-imports/{id}")
	RecordImportResponse get(@Parameter(description = "Id of the import.") @PathVariable String id) {
		return this.recordImportService.get(id);
	}
}
