package com.knowrepo.knowledgeset.field;

import java.util.Map;

import com.knowrepo.error.FieldErrorCode;

import lombok.Getter;

@Getter
public class InvalidFieldValueException extends RuntimeException {

	private final FieldErrorCode code;
	private final Map<String, Object> params;

	public InvalidFieldValueException(FieldErrorCode code, Map<String, Object> params) {
		super("Invalid field value: " + code);
		this.code = code;
		this.params = params;
	}
}
