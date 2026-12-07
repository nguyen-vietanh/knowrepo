package com.knowrepo.knowledgeset;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeSetService {

	KnowledgeSetRepository knowledgeSetRepository;
	KnowledgeTemplateRepository knowledgeTemplateRepository;

	public KnowledgeSet get(String id) {
		return this.knowledgeSetRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.SET_NOT_FOUND, "Knowledge set " + id + " not found"));
	}

	/**
	 * Creates a set with an empty schema and no content template inside a template.
	 *
	 * @param templateId the template the set belongs to
	 * @param request    name and description of the set
	 * @return the saved set
	 * @throws ApiException {@code TEMPLATE_NOT_FOUND} if the template does not exist
	 */
	public KnowledgeSet create(String templateId, KnowledgeSetRequest request) {
		requireTemplate(templateId);
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateId);
		return this.knowledgeSetRepository.save(applyRequest(set, request));
	}

	/**
	 * Changes the name and description of a set and keeps its schema, content
	 * template and template.
	 *
	 * @param id      the set id
	 * @param request the new name and description
	 * @return the saved set
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 */
	public KnowledgeSet update(String id, KnowledgeSetRequest request) {
		return this.knowledgeSetRepository.save(applyRequest(get(id), request));
	}

	private void requireTemplate(String templateId) {
		if (!this.knowledgeTemplateRepository.existsById(templateId)) {
			throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.TEMPLATE_NOT_FOUND, "Knowledge template " + templateId + " not found");
		}
	}

	private KnowledgeSet applyRequest(KnowledgeSet set, KnowledgeSetRequest request) {
		set.setName(request.name());
		set.setDescription(request.description());
		return set;
	}
}
