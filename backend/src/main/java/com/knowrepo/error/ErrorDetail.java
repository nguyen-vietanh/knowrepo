package com.knowrepo.error;

import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "One invalid field of a request.")
public record ErrorDetail(
	@Schema(description = "Machine-readable field error code.", example = "TOO_LONG",
		requiredMode = Schema.RequiredMode.REQUIRED)
	FieldErrorCode code,
	@Schema(description = "Paths of the fields concerned.", example = "[\"name\"]",
		requiredMode = Schema.RequiredMode.REQUIRED)
	List<String> fields,
	@Schema(description = "Values the frontend needs to build the message, such as `max` for `TOO_LONG`.",
		example = "{\"max\": 100}", requiredMode = Schema.RequiredMode.REQUIRED)
	Map<String, Object> params
) {
}
