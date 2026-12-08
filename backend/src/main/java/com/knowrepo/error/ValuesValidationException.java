package com.knowrepo.error;

import java.util.List;

import lombok.Getter;

@Getter
public class ValuesValidationException extends RuntimeException {

	private final List<ErrorDetail> details;

	public ValuesValidationException(List<ErrorDetail> details) {
		super("Request body has " + details.size() + " invalid field(s)");
		this.details = details;
	}
}
