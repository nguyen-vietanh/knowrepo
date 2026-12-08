import { deleteKnowledgeField, type KnowledgeFieldResponse } from '../api/generated'
import ConfirmDeleteDialog from '../common/ConfirmDeleteDialog'

function errorMessagesFor(key: string) {
  return {
    FIELD_IN_TEMPLATE: `Template nội dung đang dùng trường này. Hãy bỏ {{${key}}} khỏi template trước.`,
    SET_HAS_RECORDS: 'Tập đã có bản ghi nên không xoá được trường.',
    SET_NOT_FOUND: 'Tập tri thức không còn tồn tại.',
  }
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
      warning="Không thể hoàn tác."
      notFoundCode="FIELD_NOT_FOUND"
      remove={() => deleteKnowledgeField({ path: { setId, key: field.key } })}
      errorMessages={errorMessagesFor(field.key)}
      onClose={onClose}
      onDeleted={onDeleted}
    />
  )
}

export default KnowledgeFieldDeleteDialog
