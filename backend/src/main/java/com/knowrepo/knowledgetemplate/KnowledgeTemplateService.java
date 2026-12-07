package com.knowrepo.knowledgetemplate;

import java.util.List;

import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.listing.SearchTextNormalizer;
import com.knowrepo.listing.UpdatedAtSort;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeTemplateService {

	KnowledgeTemplateRepository knowledgeTemplateRepository;
	KnowledgeSetRepository knowledgeSetRepository;
	KnowledgeRecordRepository knowledgeRecordRepository;
	VectorStore vectorStore;

	/**
	 * Lists one page of templates, optionally filtered by name.
	 * <p>
	 * The query is matched ignoring accents and case, so {@code "san pham"} finds
	 * {@code "Sản phẩm"}. A {@code null} or blank query lists every template.
	 *
	 * @param query    text to search for in the template name, or {@code null}
	 * @param pageable page number, page size and sort; the sort must be by
	 *                 {@code updatedAt} only
	 * @return the requested page, ordered by {@code updatedAt} then by {@code id}
	 * @throws ApiException {@code BAD_REQUEST} if the sort is not by {@code updatedAt} only
	 */
	public Page<KnowledgeTemplate> search(String query, Pageable pageable) {
		Pageable stablePageable = UpdatedAtSort.toStablePageable(pageable);
		if (query == null || query.isBlank()) {
			return this.knowledgeTemplateRepository.findAll(stablePageable);
		}
		return this.knowledgeTemplateRepository.findBySearchTextRegex(SearchTextNormalizer.toLiteralPattern(query), stablePageable);
	}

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

	/**
	 * Deletes a template together with its sets, records and Qdrant points.
	 * <p>
	 * The template is deleted last, so if the server stops halfway the template
	 * is still there and the client can simply retry. Every step can be repeated
	 * safely.
	 *
	 * @param id the template id
	 * @throws ApiException {@code NOT_FOUND} if the template does not exist
	 */
	public void delete(String id) {
		get(id);
		this.vectorStore.delete(new FilterExpressionBuilder().eq("templateId", id).build());
		this.knowledgeRecordRepository.deleteBySetIdIn(setIdsOf(id));
		this.knowledgeSetRepository.deleteByTemplateId(id);
		this.knowledgeTemplateRepository.deleteById(id);
	}

	private List<String> setIdsOf(String templateId) {
		return this.knowledgeSetRepository.findByTemplateIdOrderByCreatedAtDesc(templateId).stream()
			.map(KnowledgeSet::getId)
			.toList();
	}

	private KnowledgeTemplate applyRequest(KnowledgeTemplate template, KnowledgeTemplateRequest request) {
		template.setName(request.name());
		template.setDescription(request.description());
		return template;
	}

}
