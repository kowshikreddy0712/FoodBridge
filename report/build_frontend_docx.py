"""Build a styled Word report from report/FRONTEND_REPORT.md."""
from __future__ import annotations

import re
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor

BASE = Path(__file__).resolve().parent
SRC = BASE / "FRONTEND_REPORT.md"
OUT = BASE / "Frontend_Report.docx"

FOREST = RGBColor(0x12, 0x21, 0x1A)
EMERALD = RGBColor(0x0E, 0x7A, 0x4F)
EMERALD_BRIGHT = RGBColor(0x1B, 0x9A, 0x66)
CORAL = RGBColor(0xC8, 0x62, 0x2C)
MUTED = RGBColor(0x5D, 0x6B, 0x63)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
CREAM_HEX = "F7F5EF"
MINT_HEX = "E4F4EC"
LINE_HEX = "E1DED2"
FOREST_HEX = "0A120E"
EMERALD_HEX = "0E7A4F"

BODY_FONT = "Segoe UI"
MONO_FONT = "Consolas"


# --------------------------------------------------------------------------
# Low-level XML helpers
# --------------------------------------------------------------------------
PPR_AFTER_SHD = (
    "w:tabs", "w:suppressAutoHyphens", "w:kinsoku", "w:wordWrap",
    "w:overflowPunct", "w:topLinePunct", "w:autoSpaceDE", "w:autoSpaceDN",
    "w:bidi", "w:adjustRightInd", "w:snapToGrid", "w:spacing", "w:ind",
    "w:contextualSpacing", "w:mirrorIndents", "w:suppressOverlap", "w:jc",
    "w:textDirection", "w:textAlignment", "w:textboxTightWrap",
    "w:outlineLvl", "w:divId", "w:cnfStyle", "w:rPr", "w:sectPr",
    "w:pPrChange",
)
PPR_AFTER_PBDR = ("w:shd",) + PPR_AFTER_SHD
TCPR_AFTER_SHD = (
    "w:noWrap", "w:tcMar", "w:textDirection", "w:tcFitText", "w:vAlign",
    "w:hideMark", "w:headers", "w:cellIns", "w:cellDel", "w:cellMerge",
    "w:tcPrChange",
)
TCPR_AFTER_MAR = TCPR_AFTER_SHD[1:]


def shade(cell_or_par, fill: str) -> None:
    """Apply background shading to a table cell or paragraph."""
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill)
    if hasattr(cell_or_par, "_tc"):
        pr = cell_or_par._tc.get_or_add_tcPr()
        pr.insert_element_before(shd, *TCPR_AFTER_SHD)
    else:
        pr = cell_or_par._p.get_or_add_pPr()
        pr.insert_element_before(shd, *PPR_AFTER_SHD)


def cell_margins(cell, top=70, start=100, bottom=70, end=100) -> None:
    tcPr = cell._tc.get_or_add_tcPr()
    mar = OxmlElement("w:tcMar")
    for name, val in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = OxmlElement(f"w:{name}")
        node.set(qn("w:w"), str(val))
        node.set(qn("w:type"), "dxa")
        mar.append(node)
    tcPr.insert_element_before(mar, *TCPR_AFTER_MAR)


def table_borders(table, color=LINE_HEX, size=4) -> None:
    tblPr = table._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), str(size))
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), color)
        borders.append(el)
    tblPr.append(borders)


def par_border(par, bottom=None, left=None) -> None:
    pPr = par._p.get_or_add_pPr()
    bdr = OxmlElement("w:pBdr")
    if bottom:
        b = OxmlElement("w:bottom")
        b.set(qn("w:val"), "single")
        b.set(qn("w:sz"), str(bottom[1]))
        b.set(qn("w:space"), "4")
        b.set(qn("w:color"), bottom[0])
        bdr.append(b)
    if left:
        b = OxmlElement("w:left")
        b.set(qn("w:val"), "single")
        b.set(qn("w:sz"), str(left[1]))
        b.set(qn("w:space"), "10")
        b.set(qn("w:color"), left[0])
        bdr.append(b)
    pPr.insert_element_before(bdr, *PPR_AFTER_PBDR)


def add_field(par, field: str) -> None:
    run = par.add_run()
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = f" {field} "
    fld_sep = OxmlElement("w:fldChar")
    fld_sep.set(qn("w:fldCharType"), "separate")
    txt = OxmlElement("w:t")
    txt.text = "1"
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run._r.append(fld_begin)
    run._r.append(instr)
    run._r.append(fld_sep)
    run._r.append(txt)
    run._r.append(fld_end)
    return run


def add_page_number(par):
    return add_field(par, "PAGE")


def set_repeat_header(row) -> None:
    trPr = row._tr.get_or_add_trPr()
    el = OxmlElement("w:tblHeader")
    el.set(qn("w:val"), "true")
    trPr.append(el)


def keep_row_together(row) -> None:
    trPr = row._tr.get_or_add_trPr()
    el = OxmlElement("w:cantSplit")
    el.set(qn("w:val"), "true")
    trPr.append(el)


# --------------------------------------------------------------------------
# Inline markdown runs
# --------------------------------------------------------------------------
TOKEN_RE = re.compile(r"(\*\*.+?\*\*|`.+?`)")


def add_inline(par, text: str, *, size: float = 9.6, color=FOREST,
               bold: bool = False, italic: bool = False) -> None:
    for part in TOKEN_RE.split(text):
        if not part:
            continue
        if part.startswith("**") and part.endswith("**"):
            run = par.add_run(part[2:-2])
            run.bold = True
            run.font.color.rgb = color
        elif part.startswith("`") and part.endswith("`"):
            run = par.add_run(part[1:-1])
            run.font.name = MONO_FONT
            run._element.rPr.rFonts.set(qn("w:eastAsia"), MONO_FONT)
            run.font.color.rgb = CORAL
            run.bold = bold
        else:
            run = par.add_run(part)
            run.bold = bold
            run.font.color.rgb = color
        run.font.name = BODY_FONT if run.font.name is None else run.font.name
        run.font.size = Pt(size)
        run.italic = italic
    par.paragraph_format.space_after = Pt(4)
    par.paragraph_format.line_spacing = 1.16


# --------------------------------------------------------------------------
# Document setup
# --------------------------------------------------------------------------
def add_page_number(par):
    return add_field(par, "PAGE")


def configure_document() -> Document:
    doc = Document()
    section = doc.sections[0]
    section.page_height = Inches(11.69)
    section.page_width = Inches(8.27)
    section.top_margin = Inches(0.72)
    section.bottom_margin = Inches(0.72)
    section.left_margin = Inches(0.8)
    section.right_margin = Inches(0.8)
    section.header_distance = Inches(0.3)
    section.footer_distance = Inches(0.32)
    section.different_first_page_header_footer = True

    normal = doc.styles["Normal"]
    normal.font.name = BODY_FONT
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), BODY_FONT)
    normal.font.size = Pt(9.6)
    normal.font.color.rgb = FOREST
    normal.paragraph_format.space_after = Pt(4)

    # Header (not on cover)
    hp = section.header.paragraphs[0]
    hp.text = ""
    hp.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    run = hp.add_run("FOODBRIDGE   ·   FRONTEND IMPLEMENTATION REPORT")
    run.font.name = BODY_FONT
    run.font.size = Pt(7.5)
    run.font.bold = True
    run.font.color.rgb = EMERALD
    par_border(hp, bottom=(LINE_HEX, 4))

    # Footer with page numbers
    fp = section.footer.paragraphs[0]
    fp.text = ""
    par_border(fp, bottom=None)
    tabs = fp.paragraph_format.tab_stops
    tabs.add_tab_stop(Inches(6.67), WD_TAB_ALIGNMENT.RIGHT)
    r = fp.add_run("FoodBridge — Intelligent Food Rescue & Redistribution")
    r.font.size = Pt(7.2)
    r.font.color.rgb = MUTED
    r.font.name = BODY_FONT
    r2 = fp.add_run("\t")
    r2.font.size = Pt(7.2)
    r3 = fp.add_run("Page ")
    r3.font.size = Pt(7.5)
    r3.font.bold = True
    r3.font.color.rgb = EMERALD
    page_run = add_page_number(fp)
    page_run.font.size = Pt(7.5)
    page_run.font.bold = True
    page_run.font.color.rgb = EMERALD

    return doc


# --------------------------------------------------------------------------
# Block renderers
# --------------------------------------------------------------------------
def render_table(doc: Document, rows: list[list[str]]) -> None:
    if not rows:
        return
    ncols = len(rows[0])
    table = doc.add_table(rows=0, cols=ncols)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.style = "Table Grid"
    table_borders(table)
    table.autofit = True
    content_w = 6.67
    if ncols == 2:
        widths = [1.7, content_w - 1.7]
    elif ncols == 3:
        widths = [1.45, 2.35, content_w - 3.8]
    else:
        widths = [content_w / ncols] * ncols

    for r_idx, row_data in enumerate(rows):
        row = table.add_row()
        keep_row_together(row)
        for c_idx in range(ncols):
            text = row_data[c_idx].strip() if c_idx < len(row_data) else ""
            cell = row.cells[c_idx]
            cell.width = Inches(widths[c_idx])
            cell_margins(cell)
            par = cell.paragraphs[0]
            par.paragraph_format.space_after = Pt(0)
            par.paragraph_format.line_spacing = 1.08
            if r_idx == 0:
                shade(cell, EMERALD_HEX)
                add_inline(par, text, size=8.2, color=WHITE, bold=True)
            else:
                if r_idx % 2 == 0:
                    shade(cell, "FBF9F4")
                add_inline(par, text, size=8.2, color=FOREST,
                           bold=(c_idx == 0 and ncols <= 3))
        if r_idx == 0:
            set_repeat_header(row)

    sp = doc.add_paragraph()
    sp.paragraph_format.space_after = Pt(4)
    sp.paragraph_format.space_before = Pt(0)
    sp.paragraph_format.line_spacing = 0.5


def render_code(doc: Document, lines: list[str]) -> None:
    for i, line in enumerate(lines):
        p = doc.add_paragraph()
        p.paragraph_format.left_indent = Inches(0.12)
        p.paragraph_format.right_indent = Inches(0.12)
        p.paragraph_format.space_before = Pt(5 if i == 0 else 0)
        p.paragraph_format.space_after = Pt(5 if i == len(lines) - 1 else 0)
        p.paragraph_format.line_spacing = 1.05
        shade(p, CREAM_HEX)
        run = p.add_run(line if line else " ")
        run.font.name = MONO_FONT
        run._element.rPr.rFonts.set(qn("w:eastAsia"), MONO_FONT)
        run.font.size = Pt(8.3)
        run.font.color.rgb = FOREST


def render_blockquote(doc: Document, text: str) -> None:
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Inches(0.08)
    p.paragraph_format.space_before = Pt(5)
    p.paragraph_format.space_after = Pt(8)
    p.paragraph_format.line_spacing = 1.18
    shade(p, MINT_HEX)
    par_border(p, left=(EMERALD_HEX, 24))
    add_inline(p, text, size=10.2, color=FOREST, italic=False)


def render_hr(doc: Document) -> None:
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(2)
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.line_spacing = 0.6
    par_border(p, bottom=(LINE_HEX, 4))


def heading(doc: Document, text: str, level: int) -> None:
    p = doc.add_paragraph()
    pf = p.paragraph_format
    if level == 1:
        pf.space_before = Pt(15)
        pf.space_after = Pt(6)
        pf.keep_with_next = True
        run = p.add_run(text)
        run.font.name = BODY_FONT
        run.font.size = Pt(16)
        run.font.bold = True
        run.font.color.rgb = EMERALD
        par_border(p, bottom=(LINE_HEX, 6))
    else:
        pf.space_before = Pt(9)
        pf.space_after = Pt(3)
        pf.keep_with_next = True
        run = p.add_run(text)
        run.font.name = BODY_FONT
        run.font.size = Pt(11.5)
        run.font.bold = True
        run.font.color.rgb = FOREST


def add_bullet(doc: Document, text: str, numbered: bool = False, marker: str = "") -> None:
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Inches(0.22)
    p.paragraph_format.first_line_indent = Inches(-0.2)
    p.paragraph_format.space_after = Pt(3)
    p.paragraph_format.line_spacing = 1.12
    lead = f"{marker}  " if marker else ("•  " if not numbered else "•  ")
    r = p.add_run(lead)
    r.font.name = BODY_FONT
    r.font.size = Pt(9.6)
    r.font.color.rgb = EMERALD if not numbered else CORAL
    r.font.bold = True
    add_inline(p, text, size=9.6, color=FOREST)
    p.paragraph_format.space_after = Pt(3)


# --------------------------------------------------------------------------
# Cover + body
# --------------------------------------------------------------------------
def build_cover(doc: Document, meta_lines: list[str]) -> None:
    # top spacing
    for _ in range(3):
        p = doc.add_paragraph()
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 0.8

    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(10)
    r = p.add_run("FOODBRIDGE  ·  PRODUCT ENGINEERING REPORT")
    r.font.name = BODY_FONT
    r.font.size = Pt(9)
    r.font.bold = True
    r.font.color.rgb = EMERALD

    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(8)
    p.paragraph_format.line_spacing = 0.96
    r = p.add_run("Frontend\nImplementation Report")
    r.font.name = BODY_FONT
    r.font.size = Pt(34)
    r.font.bold = True
    r.font.color.rgb = FOREST

    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(16)
    r = p.add_run("React 18  ·  Vite 6  ·  Harvest Design System")
    r.font.name = BODY_FONT
    r.font.size = Pt(13)
    r.font.bold = True
    r.font.color.rgb = EMERALD

    # accent rule
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(14)
    par_border(p, bottom=(EMERALD_HEX, 18))
    p.paragraph_format.line_spacing = 0.5

    # meta table
    meta = []
    for line in meta_lines:
        line = line.strip()
        if not line:
            continue
        clean = line.replace("**", "")
        if ":" in clean:
            k, v = clean.split(":", 1)
            meta.append((k.strip(), v.strip()))
    if meta:
        table = doc.add_table(rows=0, cols=2)
        table.alignment = WD_TABLE_ALIGNMENT.LEFT
        table.autofit = False
        for k, v in meta:
            row = table.add_row()
            keep_row_together(row)
            c1, c2 = row.cells
            c1.width = Inches(1.65)
            c2.width = Inches(5.0)
            for c in (c1, c2):
                cell_margins(c, top=55, bottom=55, start=70, end=70)
            p1 = c1.paragraphs[0]
            p1.paragraph_format.space_after = Pt(0)
            r1 = p1.add_run(k.upper())
            r1.font.name = BODY_FONT
            r1.font.size = Pt(7.8)
            r1.font.bold = True
            r1.font.color.rgb = MUTED
            p2 = c2.paragraphs[0]
            p2.paragraph_format.space_after = Pt(0)
            add_inline(p2, v, size=9.4, color=FOREST, bold=False)
            # subtle row divider
            par_border(p2, bottom=(LINE_HEX, 4))

    # bottom note on cover
    for _ in range(4):
        p = doc.add_paragraph()
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 0.8
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(12)
    p.paragraph_format.space_after = Pt(2)
    shade(p, MINT_HEX)
    par_border(p, left=(EMERALD_HEX, 20))
    add_inline(p, "Public website, role-based workspaces, design system, API integration and production build verification for the FoodBridge React application.",
               size=9.6, color=FOREST)

    doc.add_page_break()


def build() -> None:
    text = SRC.read_text(encoding="utf-8")
    lines = text.splitlines()

    # Collect cover metadata from top block before first '---'
    meta = []
    for line in lines[1:]:
        if line.strip() == "---":
            break
        if line.strip():
            meta.append(line)

    doc = configure_document()
    build_cover(doc, meta)

    # Skip cover block (H1 + metadata + first ---)
    i = 0
    while i < len(lines):
        if lines[i].strip() == "---":
            i += 1
            break
        i += 1

    while i < len(lines):
        raw = lines[i]
        line = raw.strip()

        if not line:
            i += 1
            continue

        # code fence
        if line.startswith("```"):
            code_lines = []
            i += 1
            while i < len(lines) and not lines[i].strip().startswith("```"):
                code_lines.append(lines[i])
                i += 1
            i += 1
            render_code(doc, code_lines)
            continue

        # table
        if line.startswith("|") and i + 1 < len(lines) and re.match(r"^\s*\|?[\s:|-]+\|?\s*$", lines[i + 1]):
            rows = []
            header = [c.strip() for c in line.strip("|").split("|")]
            rows.append(header)
            i += 2
            while i < len(lines) and lines[i].strip().startswith("|"):
                rows.append([c.strip() for c in lines[i].strip().strip("|").split("|")])
                i += 1
            render_table(doc, rows)
            continue

        # headings
        if line.startswith("### "):
            heading(doc, line[4:].strip(), 2)
            i += 1
            continue
        if line.startswith("## "):
            heading(doc, line[3:].strip(), 1)
            i += 1
            continue
        if line.startswith("# "):
            i += 1
            continue

        # hr
        if line == "---":
            render_hr(doc)
            i += 1
            continue

        # blockquote
        if line.startswith(">"):
            quote = line.lstrip("> ").strip()
            i += 1
            while i < len(lines) and lines[i].strip().startswith(">"):
                quote += " " + lines[i].lstrip("> ").strip()
                i += 1
            render_blockquote(doc, quote)
            continue

        # ordered list (1. ...)
        m = re.match(r"^(\d+)\.\s+(.*)$", line)
        if m:
            add_bullet(doc, m.group(2), numbered=True, marker=f"{m.group(1)}.")
            i += 1
            continue

        # unordered list
        if line.startswith("- "):
            add_bullet(doc, line[2:].strip())
            i += 1
            continue

        # paragraph
        p = doc.add_paragraph()
        add_inline(p, line, size=9.6, color=FOREST)
        i += 1

    # core properties
    doc.core_properties.title = "FoodBridge — Frontend Implementation Report"
    doc.core_properties.subject = "React frontend architecture, design system, features and build verification"
    doc.core_properties.author = "FoodBridge Project"
    doc.core_properties.keywords = "FoodBridge, React, Vite, Harvest Design System, Frontend Report"
    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(OUT)
    print(f"Saved {OUT}")


if __name__ == "__main__":
    build()
