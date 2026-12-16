"""Строит схему маршрутов тестов из routes.json: ../ROUTES.html (для бизнеса) и ../ROUTES.md.

Запуск из любого каталога:  python -I docs/test-plan/routes/build_routes.py
Новый продукт или шаг — это новый узел в routes.json: title, path (необязательно), status, devices, note, children.
"""
import json
from html import escape
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parent
data = json.loads((HERE / 'routes.json').read_text(encoding='utf-8'))
SITE = data['site']
STATUSES = data['statuses']
LABEL = {'done': 'Расчёт проходим', 'smoke': 'Страница открывается', 'planned': 'В плане', 'skip': 'Не автоматизируем', 'check': 'Тест не проходит'}
MARK = {'done': '✅', 'smoke': '🔶', 'planned': '⬜', 'skip': '⛔', 'check': '❗'}


def walk(node):
    yield node
    for child in node.get('children', []):
        yield from walk(child)


counts = {k: 0 for k in STATUSES}
for n in walk(data['tree']):
    if n.get('status') in counts:
        counts[n['status']] += 1


def href(path):
    return path if path.startswith('http') else (SITE + path if path.startswith('/') else 'https://' + path)


# ---------- HTML ----------
def html_node(n, depth=0):
    kids = n.get('children', [])
    status = n.get('status')
    head = f'<span class="title">{escape(n["title"])}</span>'
    if status:
        head += f'<span class="chip {status}">{MARK[status]} {LABEL[status]}</span>'
    if n.get('path'):
        head += f'<a class="path" href="{escape(href(n["path"]))}" target="_blank" rel="noopener">{escape(n["path"])}</a>'
    elif n.get('prefix'):
        head += f'<span class="path">{escape(n["prefix"])}</span>'
    meta = ''
    if n.get('devices'):
        meta += f'<div class="meta"><b>Устройства:</b> {escape(n["devices"])}</div>'
    if n.get('note'):
        meta += f'<div class="meta">{escape(n["note"])}</div>'
    if kids:
        inner = ''.join(html_node(k, depth + 1) for k in kids)
        return (f'<li class="cat" data-s="{status or ""}"><details open><summary>{head}</summary>{meta}'
                f'<ul>{inner}</ul></details></li>')
    return f'<li class="leaf" data-s="{status or ""}"><div class="row">{head}</div>{meta}</li>'


legend = ''.join(
    f'<li><span class="chip {k}">{MARK[k]} {LABEL[k]}</span> {escape(v)} <b>({counts[k]})</b></li>' for k, v in STATUSES.items())

page = f'''<!DOCTYPE html>
<html lang="ru"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Маршруты автотестов по alfastrah.ru</title>
<style>
:root{{--fg:#1f2430;--mut:#5b6272;--line:#c9cfdb;--bg:#fff;--red:#c00000}}
*{{box-sizing:border-box}} body{{font:15px/1.45 Calibri,"Segoe UI",Arial,sans-serif;color:var(--fg);background:var(--bg);margin:0;padding:24px;max-width:1100px;margin-inline:auto}}
h1{{font-size:26px;margin:0 0 4px;color:#1f3864}} h2{{font-size:18px;color:var(--red);margin:28px 0 8px}}
.sub{{color:var(--mut);margin:0 0 16px}}
.legend{{list-style:none;padding:0;margin:0;display:grid;gap:6px}}
.bar{{display:flex;gap:8px;flex-wrap:wrap;margin:16px 0}}
button{{font:inherit;padding:6px 12px;border:1px solid var(--line);background:#f6f7fa;border-radius:6px;cursor:pointer}}
button[aria-pressed=true]{{background:#1f3864;color:#fff;border-color:#1f3864}}
ul.tree,ul.tree ul{{list-style:none;margin:0;padding-left:26px;position:relative}}
ul.tree{{padding-left:0}}
ul.tree ul::before{{content:"";position:absolute;left:9px;top:0;bottom:14px;border-left:2px solid var(--line)}}
ul.tree li{{position:relative;margin:4px 0}}
ul.tree ul>li::before{{content:"";position:absolute;left:-17px;top:15px;width:15px;border-top:2px solid var(--line)}}
summary,.row{{display:flex;flex-wrap:wrap;align-items:center;gap:8px;padding:4px 8px;border-radius:6px}}
summary{{cursor:pointer;list-style-position:inside}} summary:hover{{background:#f1f3f8}}
.title{{font-weight:600}} li.cat>details>summary .title{{font-size:16px}}
.path{{font:13px Consolas,"Courier New",monospace;background:#eef1f7;border:1px solid var(--line);border-radius:4px;padding:1px 6px;color:#1f3864;text-decoration:none}}
.path:hover{{text-decoration:underline}}
.meta{{color:var(--mut);font-size:13.5px;margin:0 0 2px 8px;padding-left:8px}}
.chip{{font-size:12.5px;border-radius:999px;padding:1px 9px;border:1px solid;white-space:nowrap}}
.chip.done{{background:#e6f4ea;border-color:#7cc58f;color:#14532d}}
.chip.smoke{{background:#fff4e0;border-color:#f0b95c;color:#7a4a00}}
.chip.planned{{background:#eef1f7;border-color:#aab3c5;color:#3b4254}}
.chip.skip{{background:#fdeaea;border-color:#e59a9a;color:#7a1f1f}}
.chip.check{{background:#fdeaea;border-color:#c00000;color:#7a1f1f}}
.hidden{{display:none}}
.add{{border:1px solid var(--line);border-radius:8px;padding:12px 16px;background:#fafbfd}}
.add ol{{margin:6px 0 0;padding-left:20px}}
@page{{size:A4;margin:12mm}}
@media print{{*{{-webkit-print-color-adjust:exact;print-color-adjust:exact}} li.leaf{{break-inside:avoid}} .bar{{display:none}} details>*{{display:block}} body{{padding:0}}}}
</style></head><body>
<h1>Маршруты автотестов по alfastrah.ru</h1>
<p class="sub">Как тесты ходят по сайту: от главной страницы к продуктам и шагам расчёта. Обновлено {escape(data["updated"])}.
Подписи у веток — относительные ссылки сайта (по клику откроется страница на {escape(SITE)}).</p>
<h2>Обозначения</h2>
<ul class="legend">{legend}</ul>
<div class="bar" role="toolbar" aria-label="Управление деревом">
<button id="open">Развернуть всё</button><button id="close">Свернуть всё</button>
<button data-f="" aria-pressed="true">Все</button>
<button data-f="done" aria-pressed="false">Расчёт проходим</button>
<button data-f="smoke" aria-pressed="false">Только открывается</button>
<button data-f="planned" aria-pressed="false">В плане</button>
</div>
<ul class="tree">{html_node(data["tree"])}</ul>
<h2>Как добавить продукт</h2>
<div class="add">Напишите нам, и мы добавим ветку в схему и в тесты. Нужно:
<ol><li>Название продукта.</li><li>Относительная ссылка страницы или калькулятора (например, <code>/individuals/…/calc/</code>).</li>
<li>Откуда пользователь приходит (главная, лендинг, реклама, письмо) и какие шаги проходит.</li>
<li>Что считать успехом: стоимость, список программ, следующий шаг.</li>
<li>Есть ли ограничения: персональные данные, оплата, нужна авторизация.</li></ol></div>
<script>
const tree=document.querySelector('.tree');
document.getElementById('open').onclick=()=>tree.querySelectorAll('details').forEach(d=>d.open=true);
document.getElementById('close').onclick=()=>tree.querySelectorAll('details').forEach(d=>d.open=false);
document.querySelectorAll('button[data-f]').forEach(b=>b.onclick=()=>{{
  const f=b.dataset.f;
  document.querySelectorAll('button[data-f]').forEach(x=>x.setAttribute('aria-pressed',x===b));
  // лист показываем, если статус совпал; ветку — если внутри есть совпадения (или у неё самой статус совпал)
  const show=li=>{{
    const kids=[...li.querySelectorAll(':scope > details > ul > li, :scope > ul > li')];
    const own=!f||li.dataset.s===f;
    const any=kids.map(show).some(Boolean);
    const vis=own||any;
    li.classList.toggle('hidden',!vis);
    if(f&&any){{const d=li.querySelector(':scope > details');if(d)d.open=true;}}
    return vis;
  }};
  show(tree.firstElementChild);
}});
</script></body></html>
'''
(OUT / 'ROUTES.html').write_text(page, encoding='utf-8')


# ---------- Markdown ----------
def md_node(n, depth=0):
    line = '  ' * depth + '- ' + (f'{MARK[n["status"]]} ' if n.get('status') else '') + f'**{n["title"]}**'
    if n.get('path'):
        line += f' — `{n["path"]}`'
    elif n.get('prefix'):
        line += f' — `{n["prefix"]}`'
    if n.get('devices'):
        line += f' · _{n["devices"]}_'
    lines = [line]
    if n.get('note'):
        lines.append('  ' * (depth + 1) + f'- {n["note"]}')
    for k in n.get('children', []):
        lines += md_node(k, depth + 1)
    return lines


md = ['# Маршруты автотестов по alfastrah.ru', '',
      'Генерируется из `routes/routes.json` скриптом `routes/build_routes.py`; наглядная версия — [`ROUTES.html`](ROUTES.html).',
      f'Обновлено {data["updated"]}.', '', '## Обозначения', '']
md += [f'- {MARK[k]} **{LABEL[k]}** ({counts[k]}) — {v}' for k, v in STATUSES.items()]
md += ['', '## Дерево', ''] + md_node(data['tree'])
(OUT / 'ROUTES.md').write_text('\n'.join(md) + '\n', encoding='utf-8')
print('ok', counts)
