package com.knowrepo.knowledgeset.field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigInteger;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.knowrepo.error.FieldErrorCode;

class KnowledgeFieldTypeTest {

	@Test
	void textKeepsStringAsSent() {
		assertThat(KnowledgeFieldType.TEXT.toStoredValue(" a ")).isEqualTo(" a ");
	}

	@Test
	void textRejectsNonString() {
		assertInvalid(KnowledgeFieldType.TEXT, 5, FieldErrorCode.INVALID_TYPE, Map.of("type", "TEXT"));
	}

	@Test
	void textOver10000CharsIsTooLong() {
		assertInvalid(KnowledgeFieldType.TEXT, "a".repeat(10_001), FieldErrorCode.TOO_LONG, Map.of("max", 10_000));
		assertThat(KnowledgeFieldType.TEXT.toStoredValue("a".repeat(10_000))).isEqualTo("a".repeat(10_000));
	}

	@Test
	void textBlankStringIsBlank() {
		assertThat(KnowledgeFieldType.TEXT.isBlank("  ")).isTrue();
		assertThat(KnowledgeFieldType.TEXT.isBlank("")).isTrue();
		assertThat(KnowledgeFieldType.NUMBER.isBlank("")).isFalse();
	}

	@Test
	void numberStoresIntegersAsLong() {
		assertThat(KnowledgeFieldType.NUMBER.toStoredValue(12)).isEqualTo(12L);
		assertThat(KnowledgeFieldType.NUMBER.toStoredValue(BigInteger.valueOf(Long.MAX_VALUE)))
			.isEqualTo(Long.MAX_VALUE);
	}

	@Test
	void numberStoresOtherNumbersAsDouble() {
		assertThat(KnowledgeFieldType.NUMBER.toStoredValue(12.5)).isEqualTo(12.5d);
		assertThat(KnowledgeFieldType.NUMBER.toStoredValue(BigInteger.TWO.pow(70))).isInstanceOf(Double.class);
	}

	@Test
	void numberRejectsStringAndBoolean() {
		assertInvalid(KnowledgeFieldType.NUMBER, "12", FieldErrorCode.INVALID_TYPE, Map.of("type", "NUMBER"));
		assertInvalid(KnowledgeFieldType.NUMBER, true, FieldErrorCode.INVALID_TYPE, Map.of("type", "NUMBER"));
	}

	@Test
	void numberRejectsValuesTooLargeForDouble() {
		BigInteger tooLarge = new BigInteger("1".repeat(400));
		assertInvalid(KnowledgeFieldType.NUMBER, tooLarge, FieldErrorCode.INVALID_FORMAT, Map.of());
		assertInvalid(KnowledgeFieldType.NUMBER, Double.POSITIVE_INFINITY, FieldErrorCode.INVALID_FORMAT, Map.of());
	}

	@Test
	void booleanRejectsString() {
		assertInvalid(KnowledgeFieldType.BOOLEAN, "true", FieldErrorCode.INVALID_TYPE, Map.of("type", "BOOLEAN"));
		assertThat(KnowledgeFieldType.BOOLEAN.toStoredValue(false)).isEqualTo(false);
	}

	@Test
	void dateStoresUtcMidnight() {
		assertThat(KnowledgeFieldType.DATE.toStoredValue("2026-09-15"))
			.isEqualTo(Date.from(Instant.parse("2026-09-15T00:00:00Z")));
	}

	@Test
	void dateRejectsBadFormat() {
		for (String text : new String[] { "2026-02-30", "2026-9-15", "2026-09-15T00:00:00Z", "15/09/2026" }) {
			assertInvalid(KnowledgeFieldType.DATE, text, FieldErrorCode.INVALID_FORMAT, Map.of());
		}
	}

	@Test
	void dateRejectsNonString() {
		assertInvalid(KnowledgeFieldType.DATE, 20260915, FieldErrorCode.INVALID_TYPE, Map.of("type", "DATE"));
	}

	@Test
	void dateRoundTripsAsSameDay() {
		Object stored = KnowledgeFieldType.DATE.toStoredValue("2026-09-15");
		assertThat(KnowledgeFieldType.DATE.toResponseValue(stored)).isEqualTo("2026-09-15");
	}

	@Test
	void otherTypesReturnStoredValueAsIs() {
		assertThat(KnowledgeFieldType.NUMBER.toResponseValue(12L)).isEqualTo(12L);
		assertThat(KnowledgeFieldType.TEXT.toResponseValue("a")).isEqualTo("a");
		assertThat(KnowledgeFieldType.BOOLEAN.toResponseValue(true)).isEqualTo(true);
	}

	@Test
	void csvIntegerBecomesStoredLong() {
		Object cell = KnowledgeFieldType.NUMBER.fromCsvCell("-12");
		assertThat(KnowledgeFieldType.NUMBER.toStoredValue(cell)).isEqualTo(-12L);
	}

	@Test
	void csvDecimalBecomesStoredDouble() {
		Object cell = KnowledgeFieldType.NUMBER.fromCsvCell("12.5");
		assertThat(KnowledgeFieldType.NUMBER.toStoredValue(cell)).isEqualTo(12.5d);
	}

	@Test
	void csvNumberInOtherFormStaysText() {
		for (String cell : new String[] { "1e5", "12,5", " 12", "abc", "12." }) {
			assertThat(KnowledgeFieldType.NUMBER.fromCsvCell(cell)).isEqualTo(cell);
		}
	}

	@Test
	void csvTrueAndFalseBecomeBooleans() {
		assertThat(KnowledgeFieldType.BOOLEAN.fromCsvCell("true")).isEqualTo(Boolean.TRUE);
		assertThat(KnowledgeFieldType.BOOLEAN.fromCsvCell("false")).isEqualTo(Boolean.FALSE);
	}

	@Test
	void csvBooleanInOtherFormStaysText() {
		for (String cell : new String[] { "TRUE", "1", "yes" }) {
			assertThat(KnowledgeFieldType.BOOLEAN.fromCsvCell(cell)).isEqualTo(cell);
		}
	}

	@Test
	void csvTextAndDateStayText() {
		assertThat(KnowledgeFieldType.TEXT.fromCsvCell("a,b")).isEqualTo("a,b");
		assertThat(KnowledgeFieldType.DATE.fromCsvCell("2026-09-15")).isEqualTo("2026-09-15");
	}

	private void assertInvalid(KnowledgeFieldType type, Object value, FieldErrorCode code,
		Map<String, Object> params) {
		InvalidFieldValueException exception = catchThrowableOfType(InvalidFieldValueException.class,
			() -> type.toStoredValue(value));
		assertThat(exception).as("%s rejects %s", type, value).isNotNull();
		assertThat(exception.getCode()).isEqualTo(code);
		assertThat(exception.getParams()).isEqualTo(params);
	}
}
