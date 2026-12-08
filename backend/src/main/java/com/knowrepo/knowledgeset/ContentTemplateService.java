package com.knowrepo.knowledgeset;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorDetail;
import com.knowrepo.error.FieldErrorCode;
import com.knowrepo.error.ValuesValidationException;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ContentTemplateService {

	KnowledgeSetService knowledgeSetService;
	KnowledgeSetRepository knowledgeSetRepository;

	/**
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 */
	public ContentTemplateResponse get(String setId) {
		return ContentTemplateResponse.from(this.knowledgeSetService.get(setId));
	}

	/**
	 * Replaces the content template of a set, stored exactly as sent.
	 *
	 * @throws ApiException               {@code SET_NOT_FOUND} if the set does not exist
	 * @throws ValuesValidationException {@code UNKNOWN_PLACEHOLDER} for each placeholder
	 *                                    that is not a field key of the set
	 */
	public ContentTemplateResponse update(String setId, ContentTemplateRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		rejectUnknownPlaceholders(set, request.contentTemplate());
		set.setContentTemplate(request.contentTemplate());
		return ContentTemplateResponse.from(this.knowledgeSetRepository.save(set));
	}

	private void rejectUnknownPlaceholders(KnowledgeSet set, String contentTemplate) {
		List<String> keys = set.getFields().stream().map(KnowledgeField::key).toList();
		List<ErrorDetail> details = ContentTemplatePlaceholders.findAll(contentTemplate).stream()
			.filter(placeholder -> !keys.contains(placeholder))
			.map(this::unknownPlaceholder)
			.toList();
		if (!details.isEmpty()) {
			throw new ValuesValidationException(details);
		}
	}

	private ErrorDetail unknownPlaceholder(String placeholder) {
		return new ErrorDetail(FieldErrorCode.UNKNOWN_PLACEHOLDER, List.of("contentTemplate"),
			Map.of("placeholder", placeholder));
	}
}
