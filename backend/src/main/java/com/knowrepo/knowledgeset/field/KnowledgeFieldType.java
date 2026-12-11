package com.knowrepo.knowledgeset.field;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.Map;

import com.knowrepo.error.FieldErrorCode;

public enum KnowledgeFieldType {
	TEXT {
		@Override
		public Object toStoredValue(Object jsonValue) {
			if (!(jsonValue instanceof String text)) {
				throw invalidType();
			}
			if (text.length() > MAX_TEXT_LENGTH) {
				throw new InvalidFieldValueException(FieldErrorCode.TOO_LONG, Map.of("max", MAX_TEXT_LENGTH));
			}
			return text;
		}

		@Override
		public boolean isBlank(Object jsonValue) {
			return jsonValue instanceof String text && text.isBlank();
		}
	},
	NUMBER {
		@Override
		public Object toStoredValue(Object jsonValue) {
			if (jsonValue instanceof Integer || jsonValue instanceof Long) {
				return ((Number) jsonValue).longValue();
			}
			if (jsonValue instanceof BigInteger integer && integer.bitLength() < Long.SIZE) {
				return integer.longValue();
			}
			if (jsonValue instanceof Number number) {
				return toFiniteDouble(number);
			}
			throw invalidType();
		}

		private double toFiniteDouble(Number number) {
			double value = number.doubleValue();
			if (!Double.isFinite(value)) {
				throw new InvalidFieldValueException(FieldErrorCode.INVALID_FORMAT, Map.of());
			}
			return value;
		}
	},
	BOOLEAN {
		@Override
		public Object toStoredValue(Object jsonValue) {
			if (!(jsonValue instanceof Boolean)) {
				throw invalidType();
			}
			return jsonValue;
		}
	},
	DATE {
		@Override
		public Object toStoredValue(Object jsonValue) {
			if (!(jsonValue instanceof String text)) {
				throw invalidType();
			}
			return Date.from(parseDate(text).atStartOfDay(ZoneOffset.UTC).toInstant());
		}

		@Override
		public Object toResponseValue(Object storedValue) {
			return ((Date) storedValue).toInstant().atZone(ZoneOffset.UTC).toLocalDate().toString();
		}

		private LocalDate parseDate(String text) {
			try {
				return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
			} catch (DateTimeParseException exception) {
				throw new InvalidFieldValueException(FieldErrorCode.INVALID_FORMAT, Map.of());
			}
		}
	};

	private static final int MAX_TEXT_LENGTH = 10_000;

	public abstract Object toStoredValue(Object jsonValue);

	public Object toResponseValue(Object storedValue) {
		return storedValue;
	}

	public boolean isBlank(Object jsonValue) {
		return false;
	}

	InvalidFieldValueException invalidType() {
		return new InvalidFieldValueException(FieldErrorCode.INVALID_TYPE, Map.of("type", name()));
	}
}
