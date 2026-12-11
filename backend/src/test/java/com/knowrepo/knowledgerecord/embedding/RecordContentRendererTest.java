package com.knowrepo.knowledgerecord.embedding;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;

class RecordContentRendererTest {

	private static final List<KnowledgeField> FIELDS = List.of(
		new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
		new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false),
		new KnowledgeField("inStock", "Còn hàng", KnowledgeFieldType.BOOLEAN, false),
		new KnowledgeField("releasedOn", "Ngày ra mắt", KnowledgeFieldType.DATE, false));

	@Test
	void fillsEveryFieldType() {
		Map<String, Object> values = Map.of("name", "Phone X", "price", 12000000L, "inStock", true,
			"releasedOn", Date.from(Instant.parse("2026-09-15T00:00:00Z")));

		String text = render("{{name}} giá {{price}}, còn hàng: {{inStock}}, ra mắt {{releasedOn}}", values);

		assertThat(text).isEqualTo("Phone X giá 12000000, còn hàng: true, ra mắt 2026-09-15");
	}

	@Test
	void falseRendersFalse() {
		assertThat(render("{{inStock}}", Map.of("inStock", false))).isEqualTo("false");
	}

	@Test
	void fractionalDoubleRendersPlain() {
		assertThat(render("{{price}}", Map.of("price", 12000000.5d))).isEqualTo("12000000.5");
	}

	@Test
	void wholeDoubleRendersPlain() {
		assertThat(render("{{price}}", Map.of("price", 1.0E7d))).isEqualTo("10000000");
	}

	@Test
	void smallDoubleWritesEveryZero() {
		assertThat(render("{{price}}", Map.of("price", 5.0E-7d))).isEqualTo("0.0000005");
	}

	@Test
	void missingValueRendersEmpty() {
		assertThat(render("[{{price}}]", Map.of())).isEqualTo("[]");
	}

	@Test
	void repeatedPlaceholderIsFilledEveryTime() {
		assertThat(render("{{name}}/{{name}}", Map.of("name", "A"))).isEqualTo("A/A");
	}

	@Test
	void textWithoutPlaceholdersIsUnchanged() {
		assertThat(render("{x} và {{", Map.of())).isEqualTo("{x} và {{");
	}

	private String render(String contentTemplate, Map<String, Object> values) {
		return RecordContentRenderer.render(contentTemplate, FIELDS, values);
	}
}
