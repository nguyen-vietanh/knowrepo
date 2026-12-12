package com.knowrepo.knowledgerecord.recordimport;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.knowrepo.error.ErrorDetail;
import com.knowrepo.error.FieldErrorCode;
import com.knowrepo.error.ValuesValidationException;
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;

class RecordCsvReaderTest {

	private static final List<KnowledgeField> FIELDS = List.of(
		new KnowledgeField("name", "Name", KnowledgeFieldType.TEXT, true),
		new KnowledgeField("price", "Price", KnowledgeFieldType.NUMBER, false),
		new KnowledgeField("inStock", "In stock", KnowledgeFieldType.BOOLEAN, false),
		new KnowledgeField("releasedOn", "Released on", KnowledgeFieldType.DATE, false));

	@Test
	void readsEveryFieldType() {
		assertThat(read("name,price,inStock,releasedOn\nPhone X,12000000,true,2026-09-15\n")).containsExactly(Map.of(
			"name", "Phone X",
			"price", 12000000L,
			"inStock", true,
			"releasedOn", Date.from(Instant.parse("2026-09-15T00:00:00Z"))));
	}

	@Test
	void emptyOptionalCellIsNotStored() {
		assertThat(read("name,price\nPhone X,\n")).containsExactly(Map.of("name", "Phone X"));
	}

	@Test
	void columnsMayComeInAnyOrderAndOptionalOnesMayBeMissing() {
		assertThat(read("price,name\n5,A\n")).containsExactly(Map.of("name", "A", "price", 5L));
	}

	@Test
	void excelFileWithBomAndCrlfIsRead() {
		assertThat(read("﻿name,price\r\nA,1\r\n")).containsExactly(Map.of("name", "A", "price", 1L));
	}

	@Test
	void emptyRowsAreSkippedButCounted() {
		assertThat(errors("name,price\nA,1\n,\n\nB,x\n"))
			.containsExactly(rowError(FieldErrorCode.INVALID_TYPE, "price", Map.of("type", "NUMBER", "row", 5L)));
	}

	@Test
	void quotedCellWithLineBreakIsOneRow() {
		assertThat(errors("name,price\n\"A, \"\"big\"\"\nphone\",1\nB,x\n"))
			.containsExactly(rowError(FieldErrorCode.INVALID_TYPE, "price", Map.of("type", "NUMBER", "row", 3L)));
		assertThat(read("name,price\n\"A, \"\"big\"\"\nphone\",1\nB,2\n").getFirst())
			.containsEntry("name", "A, \"big\"\nphone");
	}

	@Test
	void headerOnlyFileImportsNothing() {
		assertThat(read("name,price\n")).isEmpty();
	}

	@Test
	void unknownColumnIsReported() {
		assertThat(errors("name,colour\nA,red\n")).containsExactly(headerError(FieldErrorCode.UNKNOWN_FIELD, "colour"));
	}

	@Test
	void missingRequiredColumnIsReported() {
		assertThat(errors("price\n1\n")).containsExactly(headerError(FieldErrorCode.REQUIRED, "name"));
	}

	@Test
	void duplicateColumnIsReported() {
		assertThat(errors("name,name\nA,B\n")).containsExactly(headerError(FieldErrorCode.DUPLICATE_COLUMN, "name"));
	}

	@Test
	void headerErrorsStopRowChecks() {
		assertThat(errors("name,colour\n,red\n")).containsExactly(headerError(FieldErrorCode.UNKNOWN_FIELD, "colour"));
	}

	@Test
	void rowValueErrorsHaveRowAndKey() {
		assertThat(errors("name,price,releasedOn\n,abc,2026-13-01\n")).containsExactly(
			rowError(FieldErrorCode.REQUIRED, "name", Map.of("row", 2L)),
			rowError(FieldErrorCode.INVALID_TYPE, "price", Map.of("type", "NUMBER", "row", 2L)),
			rowError(FieldErrorCode.INVALID_FORMAT, "releasedOn", Map.of("row", 2L)));
	}

	@Test
	void rowWithWrongCellCountIsInvalidCsv() {
		assertThat(errors("name,price\nA,1,extra\n"))
			.containsExactly(new ErrorDetail(FieldErrorCode.INVALID_CSV, List.of(), Map.of("row", 2L)));
	}

	@Test
	void emptyFileIsInvalidCsv() {
		assertThat(errors(new byte[0])).containsExactly(invalidCsv());
	}

	@Test
	void fileWithoutHeaderIsInvalidCsv() {
		for (String csv : List.of("\nname\nA\n", ",\n,\n", "\n")) {
			assertThat(errors(csv)).as(csv).containsExactly(invalidCsv());
		}
	}

	@Test
	void unclosedQuoteIsInvalidCsv() {
		assertThat(errors("name\n\"A\n")).containsExactly(invalidCsv());
	}

	@Test
	void invalidUtf8IsInvalidCsv() {
		ByteArrayOutputStream csv = new ByteArrayOutputStream();
		csv.writeBytes("name\n".getBytes(UTF_8));
		csv.writeBytes(new byte[] { (byte) 0xC3, (byte) 0x28 });
		assertThat(errors(csv.toByteArray())).containsExactly(invalidCsv());
	}

	@Test
	void atMostOneHundredErrorsAreReported() {
		String csv = "name,price\n" + "A,x\n".repeat(150);
		List<ErrorDetail> errors = errors(csv);
		assertThat(errors).hasSize(100);
		assertThat(errors.getLast().params()).containsEntry("row", 101L);
	}

	private List<Map<String, Object>> read(String csv) {
		return RecordCsvReader.read(csv.getBytes(UTF_8), FIELDS);
	}

	private List<ErrorDetail> errors(String csv) {
		return errors(csv.getBytes(UTF_8));
	}

	private List<ErrorDetail> errors(byte[] csv) {
		ValuesValidationException exception = catchThrowableOfType(ValuesValidationException.class,
			() -> RecordCsvReader.read(csv, FIELDS));
		assertThat(exception).isNotNull();
		return exception.getDetails();
	}

	private ErrorDetail rowError(FieldErrorCode code, String key, Map<String, Object> params) {
		return new ErrorDetail(code, List.of(key), params);
	}

	private ErrorDetail headerError(FieldErrorCode code, String column) {
		return new ErrorDetail(code, List.of(column), Map.of());
	}

	private ErrorDetail invalidCsv() {
		return new ErrorDetail(FieldErrorCode.INVALID_CSV, List.of(), Map.of());
	}
}
