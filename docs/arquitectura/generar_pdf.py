"""Genera documentacion.pdf a partir de documentacion.md y los PNG de diagramas/.

Requisitos: Python 3 con el paquete `markdown` y Google Chrome.
Antes, si cambió algún .puml:  java -jar plantuml.jar -tpng -charset UTF-8 diagramas/*.puml
Uso:  python3 generar_pdf.py
"""
import pathlib
import re
import subprocess

import markdown

DIR = pathlib.Path(__file__).resolve().parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

md = (DIR / "documentacion.md").read_text(encoding="utf-8")

# python-markdown exige una línea en blanco antes de una lista y 4 espacios para anidar
md = re.sub(r"^(?![-\d ])(\S[^\n]*)\n(- |\d+\. )", r"\1\n\n\2", md, flags=re.M)
md = re.sub(r"^  (- |\d+\. )", r"    \1", md, flags=re.M)

# Los diagramas anchos van en página horizontal; el de componentes cabe en vertical
def figura(nombre, titulo=""):
    img = f'<img src="diagramas/{nombre}.png">'
    if nombre == "componentes":
        return img
    return f'<div class="horizontal"><h4>{titulo}</h4>{img}</div>'

md = re.sub(r"Diagrama: `diagramas/([\w-]+)\.puml`\.( ?)([^\n]*)",
            lambda m: f"{m.group(3)}\n\n{figura(m.group(1))}", md)

# Después de la tabla de secuencias, cada diagrama en el orden de la tabla
secuencias = ["listar", "crear", "editar", "eliminar", "eliminar-seleccionados"]
imgs = "\n\n".join(figura(f"secuencia-{n}", f"Secuencia: {n.replace('-', ' ')}") for n in secuencias)
md = md.replace("### Pruebas que respaldan los diagramas", f"{imgs}\n\n### Pruebas que respaldan los diagramas")

body = markdown.markdown(md, extensions=["tables", "fenced_code"])
html = f"""<!doctype html><html lang="es"><head><meta charset="utf-8">
<style>
@page {{ size: Letter; margin: 2cm 1.8cm; }}
@page horizontal {{ size: Letter landscape; margin: 1.2cm; }}
.horizontal {{ page: horizontal; break-before: page; break-after: page; }}
.horizontal img {{ max-height: 17cm; }}
body {{ font-family: -apple-system, "Helvetica Neue", Arial, sans-serif; font-size: 10.5pt; line-height: 1.45; color: #1a1a1a; }}
h1 {{ font-size: 20pt; border-bottom: 2px solid #333; padding-bottom: 6px; }}
h2 {{ font-size: 15pt; margin-top: 28px; break-before: page; }}
h3 {{ font-size: 12pt; margin-top: 20px; }}
h4 {{ font-size: 11pt; }}
table {{ border-collapse: collapse; width: 100%; margin: 8px 0 14px; font-size: 9pt; break-inside: auto; }}
th, td {{ border: 1px solid #bbb; padding: 4px 6px; vertical-align: top; text-align: left; }}
th {{ background: #eee; }}
tr {{ break-inside: avoid; }}
code {{ font-family: Menlo, monospace; font-size: 8.5pt; background: #f3f3f3; padding: 0 2px; }}
pre {{ background: #f3f3f3; padding: 8px; font-size: 8.5pt; white-space: pre-wrap; }}
img {{ max-width: 100%; display: block; margin: 10px auto; break-inside: avoid; }}
blockquote {{ color: #555; border-left: 3px solid #ccc; margin: 0; padding-left: 10px; }}
hr {{ display: none; }}
</style></head><body>{body}</body></html>"""

out_html = DIR / "documentacion.html"
out_html.write_text(html, encoding="utf-8")
subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                f"--print-to-pdf={DIR / 'documentacion.pdf'}", out_html.as_uri()],
               check=True, capture_output=True)
out_html.unlink()
print("Generado:", DIR / "documentacion.pdf")
