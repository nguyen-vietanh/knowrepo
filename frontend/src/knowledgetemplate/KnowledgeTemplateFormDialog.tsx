import { createKnowledgeTemplate, updateKnowledgeTemplate, type KnowledgeTemplateResponse } from '../api/generated'
import NameDescriptionFormDialog, { type NameDescription } from '../common/NameDescriptionFormDialog'

type KnowledgeTemplateFormDialogProps = {
  template?: KnowledgeTemplateResponse
  onClose: () => void
  onSaved: (saved: KnowledgeTemplateResponse) => void
  onNotFound: () => void
}

function saveTemplate(template: KnowledgeTemplateResponse | undefined, body: NameDescription) {
  return template
    ? updateKnowledgeTemplate({ path: { id: template.id }, body })
    : createKnowledgeTemplate({ body })
}

function KnowledgeTemplateFormDialog({ template, onClose, onSaved, onNotFound }: KnowledgeTemplateFormDialogProps) {
  return (
    <NameDescriptionFormDialog
      title={template ? 'Sửa mẫu tri thức' : 'Tạo mẫu tri thức'}
      submitLabel={template ? 'Lưu' : 'Tạo'}
      initial={template}
      notFoundCode="TEMPLATE_NOT_FOUND"
      save={(body) => saveTemplate(template, body)}
      onClose={onClose}
      onSaved={onSaved}
      onNotFound={onNotFound}
    />
  )
}

export default KnowledgeTemplateFormDialog
