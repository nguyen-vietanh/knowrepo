package com.knowrepo.error;

import java.util.List;
import java.util.Map;

public record ErrorDetail(FieldErrorCode code, List<String> fields, Map<String, Object> params) {
}