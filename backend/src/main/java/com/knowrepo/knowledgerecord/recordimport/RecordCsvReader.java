package com.knowrepo.knowledgerecord.recordimport;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import com.knowrepo.error.ErrorDetail;
import com.knowrepo.error.FieldErrorCode;
import com.knowrepo.error.ValuesValidationException;
import com.knowrepo.knowledgerecord.RecordValues;
import com.knowrepo.knowledgeset.field.KnowledgeField;

final class RecordCsvReader {

	private static final CSVFormat FORMAT = CSVFormat.RFC4180.builder().setIgnoreEmptyLines(false).get();
	private static final String BYTE_ORDER_MARK = "﻿";
	private static final String VALUES_PATH_PREFIX = "values.";
	private static final String ROW_PARAM = "row";
	private static final int MAX_ERRORS = 100;

	private RecordCsvReader() {
	}

	static List<Map<String, Object>> read(byte[] csv, List<KnowledgeField> fields) {
		try (CSVParser parser = CSVParser.parse(decode(csv), FORMAT)) {
			Iterator<CSVRecord> records = parser.iterator();
			if (!records.hasNext()) {
				throw invalidCsv(Map.of());
			}
			CSVRecord header = records.next();
			if (isEmpty(header)) {
				throw invalidCsv(Map.of());
			}
			List<KnowledgeField> columns = readHeader(header.toList(), fields);
			return readRows(records, columns, fields);
		} catch (IOException | UncheckedIOException exception) {
			throw invalidCsv(Map.of());
		}
	}

	private static String decode(byte[] csv) {
		try {
			String text = UTF_8.newDecoder()
				.onMalformedInput(CodingErrorAction.REPORT)
				.decode(ByteBuffer.wrap(csv))
				.toString();
			return text.startsWith(BYTE_ORDER_MARK) ? text.substring(BYTE_ORDER_MARK.length()) : text;
		} catch (CharacterCodingException exception) {
			throw invalidCsv(Map.of());
		}
	}

	private static List<KnowledgeField> readHeader(List<String> header, List<KnowledgeField> fields) {
		Map<String, KnowledgeField> fieldsByKey = fields.stream()
			.collect(Collectors.toMap(KnowledgeField::key, Function.identity()));
		List<ErrorDetail> errors = new ArrayList<>(columnErrors(header, fieldsByKey));
		errors.addAll(missingRequiredColumnErrors(header, fields));
		if (!errors.isEmpty()) {
			throw validationFailure(errors);
		}
		return header.stream().map(fieldsByKey::get).toList();
	}

	private static List<ErrorDetail> columnErrors(List<String> header, Map<String, KnowledgeField> fieldsByKey) {
		List<ErrorDetail> errors = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		Set<String> duplicates = new HashSet<>();
		for (String column : header) {
			if (!seen.add(column)) {
				if (duplicates.add(column)) {
					errors.add(columnError(FieldErrorCode.DUPLICATE_COLUMN, column));
				}
			} else if (!fieldsByKey.containsKey(column)) {
				errors.add(columnError(FieldErrorCode.UNKNOWN_FIELD, column));
			}
		}
		return errors;
	}

	private static List<ErrorDetail> missingRequiredColumnErrors(List<String> header, List<KnowledgeField> fields) {
		return fields.stream()
			.filter(field -> field.required() && !header.contains(field.key()))
			.map(field -> columnError(FieldErrorCode.REQUIRED, field.key()))
			.toList();
	}

	private static List<Map<String, Object>> readRows(Iterator<CSVRecord> records, List<KnowledgeField> columns,
		List<KnowledgeField> fields) {
		List<Map<String, Object>> rows = new ArrayList<>();
		List<ErrorDetail> errors = new ArrayList<>();
		while (records.hasNext() && errors.size() < MAX_ERRORS) {
			CSVRecord record = records.next();
			if (isEmpty(record)) {
				continue;
			}
			try {
				rows.add(readRow(record, columns, fields));
			} catch (ValuesValidationException exception) {
				errors.addAll(exception.getDetails());
			}
		}
		if (!errors.isEmpty()) {
			throw validationFailure(errors);
		}
		return rows;
	}

	private static boolean isEmpty(CSVRecord record) {
		return record.stream().allMatch(String::isEmpty);
	}

	private static Map<String, Object> readRow(CSVRecord record, List<KnowledgeField> columns,
		List<KnowledgeField> fields) {
		long row = record.getRecordNumber();
		if (record.size() != columns.size()) {
			throw invalidCsv(Map.of(ROW_PARAM, row));
		}
		try {
			return RecordValues.toStored(fields, cellValues(record, columns));
		} catch (ValuesValidationException exception) {
			throw new ValuesValidationException(exception.getDetails().stream()
				.map(detail -> withRow(detail, row))
				.toList());
		}
	}

	private static Map<String, Object> cellValues(CSVRecord record, List<KnowledgeField> columns) {
		Map<String, Object> values = new HashMap<>();
		for (int index = 0; index < columns.size(); index++) {
			String cell = record.get(index);
			KnowledgeField field = columns.get(index);
			if (!cell.isEmpty()) {
				values.put(field.key(), field.type().fromCsvCell(cell));
			}
		}
		return values;
	}

	private static ErrorDetail withRow(ErrorDetail detail, long row) {
		List<String> keys = detail.fields().stream()
			.map(path -> path.substring(VALUES_PATH_PREFIX.length()))
			.toList();
		Map<String, Object> params = new HashMap<>(detail.params());
		params.put(ROW_PARAM, row);
		return new ErrorDetail(detail.code(), keys, params);
	}

	private static ErrorDetail columnError(FieldErrorCode code, String column) {
		return new ErrorDetail(code, List.of(column), Map.of());
	}

	private static ValuesValidationException invalidCsv(Map<String, Object> params) {
		return new ValuesValidationException(List.of(new ErrorDetail(FieldErrorCode.INVALID_CSV, List.of(), params)));
	}

	private static ValuesValidationException validationFailure(List<ErrorDetail> errors) {
		return new ValuesValidationException(List.copyOf(errors.subList(0, Math.min(errors.size(), MAX_ERRORS))));
	}
}
