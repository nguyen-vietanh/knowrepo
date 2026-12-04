package com.knowrepo.knowledgetemplate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeTemplateService {

	KnowledgeTemplateRepository knowledgeTemplateRepository;

	public KnowledgeTemplate get(String id) {
		return this.knowledgeTemplateRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.TEMPLATE_NOT_FOUND, "Knowledge template " + id + " not found"));
	}

	public KnowledgeTemplate create(KnowledgeTemplateRequest request) {
		return this.knowledgeTemplateRepository.save(applyRequest(new KnowledgeTemplate(), request));
	}

	public KnowledgeTemplate update(String id, KnowledgeTemplateRequest request) {
		return this.knowledgeTemplateRepository.save(applyRequest(get(id), request));
	}

	private KnowledgeTemplate applyRequest(KnowledgeTemplate template, KnowledgeTemplateRequest request) {
		template.setName(request.name());
		template.setDescription(request.description());
		return template;
	}
}