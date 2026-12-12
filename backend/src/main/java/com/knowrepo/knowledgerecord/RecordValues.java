package com.knowrepo.knowledgerecord;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.knowrepo.error.ErrorDetail;
import com.knowrepo.error.FieldErrorCode;
import com.knowrepo.error.ValuesValidationException;
import com.knowrepo.knowledgeset.field.InvalidFieldValueException;
import com.knowrepo.knowledgeset.field.KnowledgeField;

public final class RecordValues {

	private static final String PATH_PREFIX = "values.";

	private RecordValues() {
	}

	public static Map<String, Object> toStored(List<KnowledgeField> fields, Map<String, Object> values) {
		Map<String, Object> stored = new HashMap<>();
		List<ErrorDetail> errors = new ArrayList<>();
		for (KnowledgeField field : fields) {
			Object value = values.get(field.key());
			if (isValueNotProvided(field, value)) {
				addErrorIfRequired(field, errors);
			} else {
				storeValue(field, value, stored, errors);
			}
		}
		errors.addAll(unknownFieldErrors(fields, values));
		if (!errors.isEmpty()) {
			throw new ValuesValidationException(errors);
		}
		return stored;
	}

	static Map<String, Object> toResponse(List<KnowledgeField> fields, Map<String, Object> stored) {
		Map<String, Object> response = new LinkedHashMap<>();
		for (KnowledgeField field : fields) {
			Object value = stored.get(field.key());
			if (value != null) {
				response.put(field.key(), field.type().toResponseValue(value));
			}
		}
		return response;
	}

	/**
	 * Tells whether the client sent no value for the field: the key is absent or its value is {@code null},
	 * or the field is required and the value is blank, e.g. a whitespace-only text.
	 */
	private static boolean isValueNotProvided(KnowledgeField field, Object value) {
		return value == null || field.required() && field.type().isBlank(value);
	}

	/**
	 * Adds a {@code REQUIRED} error when the field is required; does nothing for an optional field.
	 * Call it only for a field whose value was not provided.
	 */
	private static void addErrorIfRequired(KnowledgeField field, List<ErrorDetail> errors) {
		if (field.required()) {
			errors.add(error(FieldErrorCode.REQUIRED, field.key(), Map.of()));
		}
	}

	private static void storeValue(KnowledgeField field, Object value, Map<String, Object> stored,
		List<ErrorDetail> errors) {
		try {
			stored.put(field.key(), field.type().toStoredValue(value));
		} catch (InvalidFieldValueException exception) {
			errors.add(error(exception.getCode(), field.key(), exception.getParams()));
		}
	}

	private static List<ErrorDetail> unknownFieldErrors(List<KnowledgeField> fields, Map<String, Object> values) {
		Set<String> keys = fields.stream().map(KnowledgeField::key).collect(Collectors.toSet());
		return values.keySet().stream()
			.filter(key -> !keys.contains(key))
			.map(key -> error(FieldErrorCode.UNKNOWN_FIELD, key, Map.of()))
			.toList();
	}

	private static ErrorDetail error(FieldErrorCode code, String key, Map<String, Object> params) {
		return new ErrorDetail(code, List.of(PATH_PREFIX + key), params);
	}
}
