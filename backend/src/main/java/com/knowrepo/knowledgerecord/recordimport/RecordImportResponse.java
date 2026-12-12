package com.knowrepo.knowledgerecord.recordimport;

import java.time.Instant;
import java.util.List;

import com.knowrepo.error.ErrorDetail;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "One import of a CSV file into a knowledge set.")
public record RecordImportResponse(
	@Schema(description = "Import id.", example = "507f1f77bcf86cd799439014", requiredMode = Schema.RequiredMode.REQUIRED)
	String id,
	@Schema(description = "Id of the set the records go into.", example = "507f1f77bcf86cd799439012",
		requiredMode = Schema.RequiredMode.REQUIRED)
	String setId,
	@Schema(description = "Name of the uploaded file.", example = "products.csv",
		requiredMode = Schema.RequiredMode.REQUIRED)
	String fileName,
	@Schema(description = "Where the import is.", requiredMode = Schema.RequiredMode.REQUIRED)
	RecordImportStatus status,
	@Schema(description = "Number of records added; `0` until the status is `DONE`.", example = "0",
		requiredMode = Schema.RequiredMode.REQUIRED)
	int importedCount,
	@Schema(description = "Problems found in the file when the status is `FAILED`; otherwise empty.",
		requiredMode = Schema.RequiredMode.REQUIRED)
	List<ErrorDetail> errors,
	@Schema(description = "When the file was uploaded.", requiredMode = Schema.RequiredMode.REQUIRED)
	Instant createdAt,
	@Schema(description = "When the import last changed.", requiredMode = Schema.RequiredMode.REQUIRED)
	Instant updatedAt
) {
	static RecordImportResponse from(RecordImport recordImport) {
		return new RecordImportResponse(
			recordImport.getId(),
			recordImport.getSetId(),
			recordImport.getFileName(),
			recordImport.getStatus(),
			recordImport.getImportedCount(),
			recordImport.getErrors(),
			recordImport.getCreatedAt(),
			recordImport.getUpdatedAt()
		);
	}
}
