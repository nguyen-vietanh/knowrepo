import { deleteKnowledgeField, type KnowledgeFieldResponse } from '../api/generated'
import ConfirmDeleteDialog from '../common/ConfirmDeleteDialog'

const ERROR_MESSAGES = {
  SET_HAS_RECORDS: 'Tập đã có bản ghi nên không xoá được trường.',
  SET_NOT_FOUND: 'Tập tri thức không còn tồn tại.',
}

type KnowledgeFieldDeleteDialogProps = {
  setId: string
  field: KnowledgeFieldResponse
  onClose: () => void
  onDeleted: () => void
}

function KnowledgeFieldDeleteDialog({ setId, field, onClose, onDeleted }: KnowledgeFieldDeleteDialogProps) {
  return (
    <ConfirmDeleteDialog
      title={`Xoá trường “${field.key}”?`}
      warning={`Placeholder {{${field.key}}} trong template sẽ không còn dữ liệu. Không thể hoàn tác.`}
      notFoundCode="FIELD_NOT_FOUND"
      remove={() => deleteKnowledgeField({ path: { setId, key: field.key } })}
      errorMessages={ERROR_MESSAGES}
      onClose={onClose}
      onDeleted={onDeleted}
    />
  )
}

export default KnowledgeFieldDeleteDialog
