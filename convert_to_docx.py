import docx
from docx import Document
from docx.shared import Pt, Cm, Inches, RGBColor, Emu
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn
from lxml import etree
import re
import os

# ============================================================
# Configuration
# ============================================================
MD_PATH = r"e:\SocialReading\基于Android社交读书APP的设计与实现 —— 毕业论文大纲（整合版）.md"
TEMPLATE_PATH = r"e:\SocialReading\毕业设计撰写格式模板.docx"
OUTPUT_PATH = r"e:\SocialReading\毕业论文.docx"

# ============================================================
# Helper Functions
# ============================================================
def makeelement(tag, attrs=None):
    """Create an XML element with namespace"""
    return etree.Element(tag, attrib=attrs or {})

def set_cell_shading(cell, color):
    """Set cell background color"""
    tc = cell._tc
    tcPr = tc.get_or_add_tcPr()
    shading = makeelement(qn('w:shd'), {
        qn('w:fill'): color,
        qn('w:val'): 'clear'
    })
    tcPr.append(shading)

def set_run_font(run, cn_font="宋体", en_font="Times New Roman", size=None, bold=None, italic=None, color=None):
    """Set font for a run with both Chinese and English fonts"""
    rPr = run._element.get_or_add_rPr()
    
    # Chinese font
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = makeelement(qn('w:rFonts'))
        rPr.append(rFonts)
    rFonts.set(qn('w:eastAsia'), cn_font)
    rFonts.set(qn('w:ascii'), en_font)
    rFonts.set(qn('w:hAnsi'), en_font)
    
    if size:
        run.font.size = size
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic
    if color:
        run.font.color.rgb = color

def set_paragraph_format(para, font_cn="宋体", font_en="Times New Roman", size=Pt(12), 
                         bold=False, italic=False, alignment=WD_ALIGN_PARAGRAPH.JUSTIFY,
                         first_line_indent=None, line_spacing=1.4, space_before=None, space_after=None):
    """Set paragraph formatting"""
    pf = para.paragraph_format
    pf.alignment = alignment
    
    # Only set first_line_indent if it's explicitly provided and positive
    if first_line_indent is not None:
        # Convert to raw EMU integer value
        raw_val = int(first_line_indent)
        if raw_val > 0:
            pf.first_line_indent = raw_val
    
    # Handle line_spacing: if it's a float < 10, treat as line spacing multiple
    if isinstance(line_spacing, float) and line_spacing < 10:
        pf.line_spacing_rule = 4  # WD_LINE_SPACING.EXACT
        pf.line_spacing = Pt(20)  # Default 20pt for 1.4x of 12pt
    else:
        pf.line_spacing = line_spacing
    
    if space_before is not None:
        pf.space_before = space_before
    if space_after is not None:
        pf.space_after = space_after
    
    # Set default font for the paragraph
    for run in para.runs:
        set_run_font(run, font_cn, font_en, size, bold, italic)

def add_formatted_para(doc, text, font_cn="宋体", font_en="Times New Roman", size=Pt(12),
                       bold=False, italic=False, alignment=WD_ALIGN_PARAGRAPH.JUSTIFY,
                       first_line_indent=None, line_spacing=1.4, space_before=None, space_after=None):
    """Add a paragraph with formatting"""
    para = doc.add_paragraph()
    set_paragraph_format(para, font_cn, font_en, size, bold, alignment, 
                        first_line_indent, line_spacing, space_before, space_after)
    
    # Handle mixed bold/non-bold text
    parts = re.split(r'(\*\*[^*]+\*\*)', text)
    for part in parts:
        if not part:
            continue
        if part.startswith('**') and part.endswith('**'):
            run = para.add_run(part[2:-2])
            set_run_font(run, font_cn, font_en, size, bold=True, italic=italic)
        else:
            run = para.add_run(part)
            set_run_font(run, font_cn, font_en, size, bold=bold, italic=italic)
    
    return para

def add_heading_styled(doc, text, level, space_before=None, space_after=None):
    """Add a styled heading matching Chinese thesis standards"""
    para = doc.add_paragraph()
    
    if level == 1:  # 章标题: 三号黑体, 居中
        set_paragraph_format(para, "黑体", "Times New Roman", Pt(16), bold=True,
                           alignment=WD_ALIGN_PARAGRAPH.CENTER,
                           space_before=Pt(24), space_after=Pt(18), line_spacing=1.4)
    elif level == 2:  # 节标题: 四号黑体, 左对齐
        set_paragraph_format(para, "黑体", "Times New Roman", Pt(14), bold=True,
                           alignment=WD_ALIGN_PARAGRAPH.LEFT,
                           space_before=Pt(18), space_after=Pt(12), line_spacing=1.4)
    elif level == 3:  # 小节标题: 小四号黑体, 左对齐
        set_paragraph_format(para, "黑体", "Times New Roman", Pt(12), bold=True,
                           alignment=WD_ALIGN_PARAGRAPH.LEFT,
                           space_before=Pt(12), space_after=Pt(6), line_spacing=1.4)
    
    run = para.add_run(text)
    set_run_font(run, "黑体", "Times New Roman", 
                 Pt(16) if level == 1 else Pt(14) if level == 2 else Pt(12),
                 bold=True)
    return para

# ============================================================
# Markdown Parser
# ============================================================
class ThesisMarkdownParser:
    def __init__(self, md_path):
        with open(md_path, 'r', encoding='utf-8') as f:
            self.content = f.read()
        self.lines = self.content.split('\n')
        self.in_code_block = False
        self.code_buffer = []
        self.in_table = False
        self.table_rows = []
        self.table_headers = []
    
    def parse(self, doc):
        i = 0
        while i < len(self.lines):
            line = self.lines[i]
            
            # Code block handling
            if line.strip().startswith('```'):
                if self.in_code_block:
                    # End of code block
                    self._add_code_block(doc, self.code_buffer)
                    self.code_buffer = []
                    self.in_code_block = False
                else:
                    self.in_code_block = True
                i += 1
                continue
            
            if self.in_code_block:
                self.code_buffer.append(line)
                i += 1
                continue
            
            # Table handling
            if '|' in line and line.strip().startswith('|'):
                if not self.in_table:
                    self.in_table = True
                    self.table_headers = self._parse_table_row(line)
                    i += 1
                    # Skip separator line
                    if i < len(self.lines) and '|' in self.lines[i]:
                        i += 1
                    continue
                else:
                    self.table_rows.append(self._parse_table_row(line))
                    i += 1
                    continue
            elif self.in_table:
                # End of table
                self._add_table(doc, self.table_headers, self.table_rows)
                self.table_headers = []
                self.table_rows = []
                self.in_table = False
            
            # Horizontal rule
            if line.strip().startswith('---') and len(line.strip()) >= 3:
                doc.add_paragraph()  # Spacer
                i += 1
                continue
            
            # Blockquote
            if line.strip().startswith('>'):
                text = line.strip()[1:].strip()
                add_formatted_para(doc, text, "楷体", "Times New Roman", Pt(10.5),
                                 italic=True, alignment=WD_ALIGN_PARAGRAPH.CENTER,
                                 space_before=Pt(6), space_after=Pt(6))
                i += 1
                continue
            
            # Headings
            heading_match = re.match(r'^(#{1,6})\s+(.+)', line)
            if heading_match:
                level = len(heading_match.group(1))
                text = heading_match.group(2).strip()
                # Map markdown heading levels to thesis heading levels
                if level == 1:  # # -> 章标题
                    add_heading_styled(doc, text, 1)
                elif level == 2:  # ## -> 节标题
                    add_heading_styled(doc, text, 2)
                elif level == 3:  # ### -> 小节标题
                    add_heading_styled(doc, text, 3)
                elif level == 4:  # #### -> 小四号标题
                    add_heading_styled(doc, text, 3)
                else:
                    add_heading_styled(doc, text, 3)
                i += 1
                continue
            
            # Empty line
            if not line.strip():
                # Add small spacer
                para = doc.add_paragraph()
                para.paragraph_format.space_before = Pt(0)
                para.paragraph_format.space_after = Pt(0)
                para.paragraph_format.line_spacing = Pt(6)
                i += 1
                continue
            
            # Regular paragraph
            self._add_paragraph(doc, line)
            i += 1
        
        # Handle any remaining table
        if self.in_table:
            self._add_table(doc, self.table_headers, self.table_rows)
    
    def _parse_table_row(self, line):
        cells = [cell.strip() for cell in line.split('|')]
        # Remove empty first and last cells
        if cells and not cells[0]:
            cells = cells[1:]
        if cells and not cells[-1]:
            cells = cells[:-1]
        return cells
    
    def _add_table(self, doc, headers, rows):
        if not headers:
            return
        
        num_cols = len(headers)
        table = doc.add_table(rows=1 + len(rows), cols=num_cols)
        table.alignment = WD_TABLE_ALIGNMENT.CENTER
        
        # Set table style
        tbl = table._tbl
        tblPr = tbl.tblPr if tbl.tblPr is not None else makeelement(qn('w:tblPr'))
        
        # Borders
        borders = makeelement(qn('w:tblBorders'))
        for border_name in ['top', 'left', 'bottom', 'right', 'insideH', 'insideV']:
            border = makeelement(qn('w:' + border_name), {
                qn('w:val'): 'single',
                qn('w:sz'): '4',
                qn('w:space'): '0',
                qn('w:color'): '000000'
            })
            borders.append(border)
        tblPr.append(borders)
        
        # Header row
        for j, header in enumerate(headers):
            cell = table.cell(0, j)
            cell.text = ''
            para = cell.paragraphs[0]
            para.alignment = WD_ALIGN_PARAGRAPH.CENTER
            run = para.add_run(header)
            set_run_font(run, "黑体", "Times New Roman", Pt(10.5), bold=True)
            para.paragraph_format.space_before = Pt(4)
            para.paragraph_format.space_after = Pt(4)
            # Set header background
            shading = makeelement(qn('w:shd'), {
                qn('w:fill'): 'D9E2F3',
                qn('w:val'): 'clear'
            })
            cell._tc.get_or_add_tcPr().append(shading)
        
        # Data rows
        for i, row in enumerate(rows):
            for j, cell_text in enumerate(row):
                if j < num_cols:
                    cell = table.cell(i + 1, j)
                    cell.text = ''
                    para = cell.paragraphs[0]
                    para.alignment = WD_ALIGN_PARAGRAPH.LEFT
                    run = para.add_run(cell_text)
                    set_run_font(run, "宋体", "Times New Roman", Pt(10.5))
                    para.paragraph_format.space_before = Pt(2)
                    para.paragraph_format.space_after = Pt(2)
        
        # Set column widths
        for row in table.rows:
            for cell in row.cells:
                cell.width = Cm(16.0 / num_cols)
        
        # Add space after table
        para = doc.add_paragraph()
        para.paragraph_format.space_before = Pt(6)
        para.paragraph_format.space_after = Pt(0)
    
    def _add_code_block(self, doc, code_lines):
        if not code_lines:
            return
        
        # Add code block as formatted paragraph
        para = doc.add_paragraph()
        para.paragraph_format.left_indent = Cm(1.0)
        para.paragraph_format.right_indent = Cm(0.5)
        para.paragraph_format.space_before = Pt(6)
        para.paragraph_format.space_after = Pt(6)
        para.paragraph_format.line_spacing = Pt(11)
        
        # Add border
        pPr = para._element.get_or_add_pPr()
        pbdr = makeelement(qn('w:pBdr'))
        for border_name in ['top', 'left', 'bottom', 'right']:
            border = makeelement(qn('w:' + border_name), {
                qn('w:val'): 'single',
                qn('w:sz'): '4',
                qn('w:space'): '4',
                qn('w:color'): 'CCCCCC'
            })
            pbdr.append(border)
        pPr.append(pbdr)
        
        # Set shading
        shading = makeelement(qn('w:shd'), {
            qn('w:fill'): 'F5F5F5',
            qn('w:val'): 'clear'
        })
        pPr.append(shading)
        
        code_text = '\n'.join(code_lines)
        run = para.add_run(code_text)
        set_run_font(run, "Consolas", "Consolas", Pt(9))
    
    def _add_paragraph(self, doc, text):
        # Check for bold text
        has_bold = '**' in text
        
        # Check for image placeholder
        if text.strip().startswith('**插入图表**'):
            para = doc.add_paragraph()
            para.alignment = WD_ALIGN_PARAGRAPH.CENTER
            para.paragraph_format.space_before = Pt(12)
            para.paragraph_format.space_after = Pt(12)
            run = para.add_run(text.strip())
            set_run_font(run, "楷体", "Times New Roman", Pt(10.5), italic=True, color=RGBColor(0x66, 0x66, 0x66))
            return
        
        # Check for list items
        if text.strip().startswith('- '):
            para = doc.add_paragraph()
            set_paragraph_format(para, "宋体", "Times New Roman", Pt(12),
                               first_line_indent=Emu(0),
                               space_before=Pt(3), space_after=Pt(3))
            # Add bullet
            run = para.add_run('• ')
            set_run_font(run, "宋体", "Times New Roman", Pt(12))
            # Add text
            text_content = text.strip()[2:]
            parts = re.split(r'(\*\*[^*]+\*\*)', text_content)
            for part in parts:
                if not part:
                    continue
                if part.startswith('**') and part.endswith('**'):
                    run = para.add_run(part[2:-2])
                    set_run_font(run, "宋体", "Times New Roman", Pt(12), bold=True)
                else:
                    run = para.add_run(part)
                    set_run_font(run, "宋体", "Times New Roman", Pt(12))
            return
        
        if re.match(r'^\d+\.\s+', text.strip()):
            para = doc.add_paragraph()
            set_paragraph_format(para, "宋体", "Times New Roman", Pt(12),
                               first_line_indent=Emu(0),
                               space_before=Pt(3), space_after=Pt(3))
            parts = re.split(r'(\*\*[^*]+\*\*)', text)
            for part in parts:
                if not part:
                    continue
                if part.startswith('**') and part.endswith('**'):
                    run = para.add_run(part[2:-2])
                    set_run_font(run, "宋体", "Times New Roman", Pt(12), bold=True)
                else:
                    run = para.add_run(part)
                    set_run_font(run, "宋体", "Times New Roman", Pt(12))
            return
        
        # Regular paragraph
        para = doc.add_paragraph()
        set_paragraph_format(para, "宋体", "Times New Roman", Pt(12),
                           first_line_indent=Emu(266700 * 2),  # 2 character indent
                           space_before=Pt(0), space_after=Pt(0))
        
        # Handle bold segments
        parts = re.split(r'(\*\*[^*]+\*\*)', text)
        for part in parts:
            if not part:
                continue
            if part.startswith('**') and part.endswith('**'):
                run = para.add_run(part[2:-2])
                set_run_font(run, "宋体", "Times New Roman", Pt(12), bold=True)
            else:
                run = para.add_run(part)
                set_run_font(run, "宋体", "Times New Roman", Pt(12))

# ============================================================
# Main
# ============================================================
def main():
    print("Loading template...")
    doc = Document(TEMPLATE_PATH)
    
    # Clear existing content (keep section properties)
    for para in doc.paragraphs:
        para.clear()
    
    # Remove existing tables
    for table in doc.tables:
        tbl = table._tbl
        tbl.getparent().remove(tbl)
    
    # Set page margins
    for section in doc.sections:
        section.page_width = Cm(21.0)
        section.page_height = Cm(29.7)
        section.left_margin = Cm(2.41)
        section.right_margin = Cm(2.41)
        section.top_margin = Cm(2.92)
        section.bottom_margin = Cm(2.79)
    
    print("Parsing Markdown...")
    parser = ThesisMarkdownParser(MD_PATH)
    parser.parse(doc)
    
    print(f"Saving to {OUTPUT_PATH}...")
    doc.save(OUTPUT_PATH)
    print("Done!")

if __name__ == '__main__':
    main()
