import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { updateContentTemplate, type ErrorDetail, type KnowledgeFieldResponse } from '../api/generated'
import { aField, fail, ok } from '../testing/apiResults'
import theme from '../theme'
import ContentTemplateFormDialog from './ContentTemplateFormDialog'

vi.mock('../api/generated')

const HINT = 'Dùng {{key}} để chèn giá trị của trường. Khi template đổi, mọi bản ghi của tập sẽ được embed lại.'

const onSaved = vi.fn()
const onSetNotFound = vi.fn()

type DialogOptions = {
  contentTemplate?: string | null
  fields?: KnowledgeFieldResponse[]
}

function renderDialog(options: DialogOptions = {}) {
  const fields = 'fields' in options ? options.fields : [aField({ key: 'name' }), aField()]
  render(
    <ThemeProvider theme={theme}>
      <ContentTemplateFormDialog
        setId="s1"
        contentTemplate={options.contentTemplate === undefined ? 'Sản phẩm {{name}}' : options.contentTemplate}
        fields={fields}
        onClose={vi.fn()}
        onSaved={onSaved}
        onSetNotFound={onSetNotFound}
      />
    </ThemeProvider>,
  )
}

function templateBox() {
  return screen.getByRole('textbox', { name: 'Template' })
}

function failValidation(...errors: ErrorDetail[]) {
  vi.mocked(updateContentTemplate).mockResolvedValue(fail({ code: 'VALIDATION_FAILED', errors }))
}

function unknownPlaceholder(placeholder: string): ErrorDetail {
  return { code: 'UNKNOWN_PLACEHOLDER', fields: ['contentTemplate'], params: { placeholder } }
}

async function save() {
  await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))
}

describe('ContentTemplateFormDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('fills in the current template', () => {
    renderDialog()

    expect(screen.getByRole('heading', { name: 'Sửa template nội dung' })).toBeInTheDocument()
    expect(templateBox()).toHaveValue('Sản phẩm {{name}}')
    expect(screen.getByText(HINT)).toBeInTheDocument()
  })

  it('starts empty without a template', () => {
    renderDialog({ contentTemplate: null })

    expect(templateBox()).toHaveValue('')
  })

  it('lists the field keys in order', () => {
    renderDialog()

    const label = screen.getByText('Key dùng được:')
    const name = screen.getByText('name')
    const price = screen.getByText('price')
    expect(label.compareDocumentPosition(name) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
    expect(name.compareDocumentPosition(price) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  it('explains there are no fields', () => {
    renderDialog({ fields: [] })

    expect(screen.getByText('Tập chưa có trường dữ liệu nào.')).toBeInTheDocument()
  })

  it('explains there are no fields while they load', () => {
    renderDialog({ fields: undefined })

    expect(screen.getByText('Tập chưa có trường dữ liệu nào.')).toBeInTheDocument()
  })

  it('sends the template exactly as typed', async () => {
    vi.mocked(updateContentTemplate).mockResolvedValue(ok({ contentTemplate: '  Giá {{price}}\n' }))
    renderDialog()

    await userEvent.clear(templateBox())
    await userEvent.click(templateBox())
    await userEvent.paste('  Giá {{price}}\n')
    await save()

    expect(updateContentTemplate).toHaveBeenCalledWith({
      path: { setId: 's1' },
      body: { contentTemplate: '  Giá {{price}}\n' },
    })
    expect(onSaved).toHaveBeenCalledWith({ contentTemplate: '  Giá {{price}}\n' })
  })

  it('keeps a line typed with Enter', async () => {
    vi.mocked(updateContentTemplate).mockResolvedValue(ok({ contentTemplate: 'a\nb' }))
    renderDialog()

    await userEvent.clear(templateBox())
    await userEvent.type(templateBox(), 'a{Enter}b')
    expect(updateContentTemplate).not.toHaveBeenCalled()
    await save()

    expect(updateContentTemplate).toHaveBeenCalledWith({ path: { setId: 's1' }, body: { contentTemplate: 'a\nb' } })
  })

  it('sends an empty template and shows REQUIRED', async () => {
    failValidation({ code: 'REQUIRED', fields: ['contentTemplate'], params: {} })
    renderDialog()

    await userEvent.clear(templateBox())
    await save()

    expect(updateContentTemplate).toHaveBeenCalledWith({ path: { setId: 's1' }, body: { contentTemplate: '' } })
    expect(await screen.findByText('Không được để trống.')).toBeInTheDocument()
    expect(screen.queryByText(HINT)).not.toBeInTheDocument()
  })

  it('shows TOO_LONG', async () => {
    failValidation({ code: 'TOO_LONG', fields: ['contentTemplate'], params: { max: 10000 } })
    renderDialog()

    await save()

    expect(await screen.findByText('Tối đa 10000 ký tự.')).toBeInTheDocument()
  })

  it('shows one unknown placeholder', async () => {
    failValidation(unknownPlaceholder('colour'))
    renderDialog()

    await save()

    expect(await screen.findByText('Không có trường với key “colour”.')).toBeInTheDocument()
  })

  it('shows two unknown placeholders', async () => {
    failValidation(unknownPlaceholder('colour'), unknownPlaceholder('size'))
    renderDialog()

    await save()

    expect(await screen.findByText('Không có trường với key “colour”. Không có trường với key “size”.'))
      .toBeInTheDocument()
  })

  it('reports a missing set', async () => {
    vi.mocked(updateContentTemplate).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderDialog()

    await save()

    expect(onSetNotFound).toHaveBeenCalled()
  })

  it('shows the generic error for anything else', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(updateContentTemplate).mockResolvedValue(fail({ code: 'BAD_REQUEST', errors: [] }))
    renderDialog()

    await save()

    expect(await screen.findByRole('alert')).toHaveTextContent('Đã xảy ra lỗi. Vui lòng thử lại.')
  })
})
