package com.knowrepo.knowledgeset;

import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;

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
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 */
	public ContentTemplateResponse update(String setId, ContentTemplateRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		set.setContentTemplate(request.contentTemplate());
		return ContentTemplateResponse.from(this.knowledgeSetRepository.save(set));
	}
}
