import DeleteOutlined from '@mui/icons-material/DeleteOutlined'
import EditOutlined from '@mui/icons-material/EditOutlined'
import { IconButton, Link, Table, TableBody, TableCell, TableHead, TableRow, Typography } from '@mui/material'
import type { MouseEvent } from 'react'
import { Link as RouterLink, useNavigate } from 'react-router-dom'
import { formatDateTime } from '../format/formatDateTime'

export type NamedItem = { id: string; name: string; description?: string; updatedAt: string }

type NamedItemTableProps<T extends NamedItem> = {
  items: T[]
  detailPath: (item: T) => string
  onEdit: (item: T) => void
  onDelete: (item: T) => void
}

function NamedItemTable<T extends NamedItem>({ items, detailPath, onEdit, onDelete }: NamedItemTableProps<T>) {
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
        {items.map((item) => (
          <TableRow
            key={item.id}
            hover
            sx={{ cursor: 'pointer' }}
            onClick={() => navigate(detailPath(item))}
          >
            <TableCell>
              <Link
                component={RouterLink}
                to={detailPath(item)}
                color="inherit"
                underline="hover"
                onClick={(event) => event.stopPropagation()}
              >
                {item.name}
              </Link>
            </TableCell>
            <TableCell>
              <Typography variant="body2" noWrap>{item.description}</Typography>
            </TableCell>
            <TableCell>{formatDateTime(item.updatedAt)}</TableCell>
            <TableCell align="right" sx={{ whiteSpace: 'nowrap', py: 0 }}>
              <IconButton aria-label={`Sửa ${item.name}`} onClick={(event) => handleAction(event, () => onEdit(item))}>
                <EditOutlined />
              </IconButton>
              <IconButton
                aria-label={`Xoá ${item.name}`}
                onClick={(event) => handleAction(event, () => onDelete(item))}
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

export default NamedItemTable
