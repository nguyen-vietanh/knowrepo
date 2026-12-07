import DeleteOutlined from '@mui/icons-material/DeleteOutlined'
import EditOutlined from '@mui/icons-material/EditOutlined'
import { IconButton, Link, Table, TableBody, TableCell, TableHead, TableRow, Typography } from '@mui/material'
import type { MouseEvent } from 'react'
import { Link as RouterLink, useNavigate } from 'react-router-dom'
import type { KnowledgeTemplateResponse } from '../api/generated'
import { formatDateTime } from '../format/formatDateTime'

type KnowledgeTemplateTableProps = {
  templates: KnowledgeTemplateResponse[]
  onEdit: (template: KnowledgeTemplateResponse) => void
  onDelete: (template: KnowledgeTemplateResponse) => void
}

function KnowledgeTemplateTable({ templates, onEdit, onDelete }: KnowledgeTemplateTableProps) {
  const navigate = useNavigate()

  function handleAction(event: MouseEvent, action: () => void) {
    event.stopPropagation()
    action()
  }

  return (
    <Table sx={{ tableLayout: 'fixed' }}>
      <TableHead>
        <TableRow>
          <TableCell sx={{ width: '30%' }}>Tên</TableCell>
          <TableCell>Mô tả</TableCell>
          <TableCell sx={{ width: 160 }}>Cập nhật</TableCell>
          <TableCell sx={{ width: 120 }} />
        </TableRow>
      </TableHead>
      <TableBody>
        {templates.map((template) => (
          <TableRow
            key={template.id}
            hover
            sx={{ cursor: 'pointer' }}
            onClick={() => navigate(`/templates/${template.id}`)}
          >
            <TableCell>
              <Link
                component={RouterLink}
                to={`/templates/${template.id}`}
                color="inherit"
                underline="hover"
                onClick={(event) => event.stopPropagation()}
              >
                {template.name}
              </Link>
            </TableCell>
            <TableCell>
              <Typography variant="body2" noWrap>{template.description}</Typography>
            </TableCell>
            <TableCell>{formatDateTime(template.updatedAt)}</TableCell>
            <TableCell align="right" sx={{ whiteSpace: 'nowrap', py: 0 }}>
              <IconButton aria-label={`Sửa ${template.name}`} onClick={(event) => handleAction(event, () => onEdit(template))}>
                <EditOutlined />
              </IconButton>
              <IconButton
                aria-label={`Xoá ${template.name}`}
                onClick={(event) => handleAction(event, () => onDelete(template))}
              >
                <DeleteOutlined />
              </IconButton>
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  )
}

export default KnowledgeTemplateTable
