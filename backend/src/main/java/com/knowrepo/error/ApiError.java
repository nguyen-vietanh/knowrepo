package com.knowrepo.error;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Error body returned by every failed request.")
public record ApiError(
	@Schema(description = "Machine-readable error code.", example = "VALIDATION_FAILED",
		requiredMode = Schema.RequiredMode.REQUIRED)
	ErrorCode code,
	@Schema(description = "English message for developers. Not meant to be shown to users.")
	String message,
	@Schema(description = "Details of each invalid field. Empty when the error is not about fields.",
		requiredMode = Schema.RequiredMode.REQUIRED)
	List<ErrorDetail> errors
) {

	public static ApiError withoutDetails(ErrorCode code, String message) {
		return new ApiError(code, message, List.of());
	}
}
