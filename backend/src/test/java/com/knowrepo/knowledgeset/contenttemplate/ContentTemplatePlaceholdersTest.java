package com.knowrepo.knowledgeset.contenttemplate;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContentTemplatePlaceholdersTest {

	@Test
	void findsPlaceholdersInOrder() {
		assertThat(ContentTemplatePlaceholders.findAll("Sản phẩm {{name}} có giá {{price}} đồng."))
			.containsExactly("name", "price");
	}

	@Test
	void textWithoutPlaceholdersHasNone() {
		assertThat(ContentTemplatePlaceholders.findAll("Văn bản tĩnh")).isEmpty();
	}

	@Test
	void repeatedPlaceholderIsListedOnce() {
		assertThat(ContentTemplatePlaceholders.findAll("{{name}} và {{name}}")).containsExactly("name");
	}

	@Test
	void contentIsKeptAsWritten() {
		assertThat(ContentTemplatePlaceholders.findAll("{{ name }} {{Name}} {{}}"))
			.containsExactly(" name ", "Name", "");
	}

	@Test
	void singleBracesAndUnclosedOpeningAreText() {
		assertThat(ContentTemplatePlaceholders.findAll("{x} {{name")).isEmpty();
	}

	@Test
	void innermostBracesFormThePlaceholder() {
		assertThat(ContentTemplatePlaceholders.findAll("{{{name}}}")).containsExactly("name");
	}
}
