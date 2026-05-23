from docx import Document

doc = Document('e:\\SocialReading\\毕业论文.docx')

print('=== 主要标题 ===')
for i, p in enumerate(doc.paragraphs):
    if p.style.name.startswith('Heading') or (p.text and len(p.text) < 50 and ('第' in p.text[:3] or p.text.startswith(('摘', 'AB', '目', '参考', '致谢', '附录')))):
        if p.text.strip():
            print(f'  [{p.style.name}] {p.text}')
