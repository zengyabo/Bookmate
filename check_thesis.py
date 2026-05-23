from docx import Document

doc = Document('e:\\SocialReading\\毕业论文.docx')

print('=== 论文结构检查 ===')
print(f'总段落数: {len(doc.paragraphs)}')
print(f'总表格数: {len(doc.tables)}')

chars = sum(len(p.text) for p in doc.paragraphs)
tables_chars = sum(len(cell.text) for table in doc.tables for row in table.rows for cell in row.cells)
print(f'段落字符数: {chars}')
print(f'表格字符数: {tables_chars}')
print(f'总字符数: {chars + tables_chars}')
print(f'约等于字数: {(chars + tables_chars) // 2}')

print('\n=== 主要标题 ===')
for p in doc.paragraphs:
    if p.style.name.startswith('Heading'):
        print(f'  [{p.style.name}] {p.text}')
