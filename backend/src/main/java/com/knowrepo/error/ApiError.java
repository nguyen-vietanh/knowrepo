package com.knowrepo.error;

import java.util.List;

public record ApiError(ErrorCode code, String message, List<ErrorDetail> errors) {

	public static ApiError withoutDetails(ErrorCode code, String message) {
		return new ApiError(code, message, List.of());
	}
}