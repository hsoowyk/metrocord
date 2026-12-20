#!/usr/bin/env python3
"""Gera app/src/main/java/app/metrocord/net/Endpoints.kt com uma função para cada endpoint do
discord.food (endpoints.tsv) que ainda não tem função própria em Api.kt.

Uso: python3 tools/gen_endpoints.py   (a partir de android-kotlin/)
"""
import re, glob, collections

TSV = 'app/src/main/assets/endpoints.tsv'
OUT = 'app/src/main/java/app/metrocord/net/Endpoints.kt'

docs = [l.rstrip('\n').split('\t') for l in open(TSV, encoding='utf-8') if l.strip()]

# Rotas que o app já chama (Api.kt e chamadas diretas a Rest).
src = ''.join(open(f, encoding='utf-8').read() for f in ['app/src/main/java/app/metrocord/net/Api.kt'])
used = []
for m in re.finditer(r'Rest\.(get|post|put|patch|delete|obj|arr)\(\s*"([^"]+)"', src):
    verb = {'obj': 'GET', 'arr': 'GET'}.get(m.group(1), m.group(1).upper())
    used.append((verb, m.group(2)))
for m in re.finditer(r'request\(\s*"(GET|POST|PUT|PATCH|DELETE)",\s*"([^"]+)"', src):
    used.append((m.group(1), m.group(2)))

def segs(p): return p.split('?')[0].strip('/').split('/')
def norm(s): return re.sub(r'\$\{[^}]*\}|\$\w+', '*', s)
used = [(m, segs(norm(p))) for m, p in used]

import os
FORCE = set()
if os.path.exists('app/build/reports/api-missing.tsv'):
    FORCE = {tuple(l.rstrip('\n').split('\t')) for l in open('app/build/reports/api-missing.tsv') if l.strip()}
# Já geradas antes continuam (a lista do teste só traz as que ainda faltam).
if os.path.exists(OUT):
    for m in re.finditer(r'`(GET|POST|PUT|PATCH|DELETE) (/[^`]*)`', open(OUT, encoding='utf-8').read()):
        FORCE.add((m.group(1), m.group(2).split('?')[0].rstrip('/')))

def covered(m, p):
    if (m, p.split('?')[0].rstrip('/')) in FORCE: return False
    ds = segs(p)
    return any(um == m and len(us) == len(ds) and all(a.startswith('{') or a == b or '*' in b for a, b in zip(ds, us)) for um, us in used)

# Placeholders que não são snowflakes numéricos.
STRING_IDS = {'connection.id', 'avatar.id', 'device.id', 'instance.location.id', 'activity_instance.composite_instance_id'}
UNAUTHED = ('authentication', )
UNAUTHED_PATHS = ('/unique-username/', '/reporting/unauthenticated', '/auth/')

def camel(name):
    words = re.sub(r'[^A-Za-z0-9 ]', ' ', name).split()
    s = words[0].lower() + ''.join(w[:1].upper() + w[1:] for w in words[1:])
    return s

def param_name(ph):
    inner = ph.strip('{}')
    base = inner.replace('.id', 'Id').replace('.', '_')
    parts = re.split(r'[_\s]+', base)
    n = parts[0] + ''.join(p[:1].upper() + p[1:] for p in parts[1:])
    return {'object': 'obj', 'type': 'type', 'in': 'inValue'}.get(n, n)

out_funcs = []
names = collections.Counter()
missing = []
for group, method, path, name in docs:
    if covered(method, path):
        continue
    missing.append((group, method, path, name))

seen = set()
for group, method, path, name in missing:
    fn = camel(name)
    if fn in seen:
        fn = fn + ''.join(w.capitalize() for w in re.split(r'[_-]', group.split('_', 1)[-1]))
    i = 2
    while fn in seen:
        fn = f'{fn}{i}'; i += 1
    seen.add(fn)
    params, kpath = [], ''
    pnames = set()
    for seg in path.split('?')[0].strip('/').split('/'):
        if seg.startswith('{') and seg.endswith('}'):
            inner = seg.strip('{}')
            pn = param_name(seg)
            while pn in pnames: pn += '2'
            pnames.add(pn)
            typ = 'Long' if inner.endswith('.id') and inner not in STRING_IDS else 'String'
            params.append(f'{pn}: {typ}')
            kpath += '/' + ('${' + pn + '}' if typ == 'Long' else '${e(' + pn + ')}')
        else:
            kpath += '/' + seg
    if path.endswith('/'):
        kpath += '/'
    auth = not (group in UNAUTHED and path.startswith(UNAUTHED_PATHS)) and not path.startswith(('/unique-username/', '/reporting/unauthenticated'))
    if method in ('GET', 'DELETE'):
        params.append('query: Map<String, Any?> = emptyMap()')
        extra = ', query = query'
        if method == 'DELETE':
            params.append('body: Any? = null'); extra += ', body = body'
    else:
        params.append(f'body: Any? = {"null" if method == "PUT" else "JSONObject()"}')
        params.append('query: Map<String, Any?> = emptyMap()')
        extra = ', body = body, query = query'
    params.append('reason: String? = null')
    extra += ', reason = reason'
    if not auth:
        extra += ', auth = false'
    doc = f'    /** {name} — `{method} {path}` ({group}) */'
    out_funcs.append((group, f'{doc}\n    suspend fun {fn}({", ".join(params)}): Any? =\n        Rest.request("{method}", "{kpath}"{extra})'))

with open(OUT, 'w', encoding='utf-8') as f:
    f.write('''// Gerado por tools/gen_endpoints.py a partir do discord.food — não editar à mão.
@file:Suppress("unused")

package app.metrocord.net

import org.json.JSONObject

/**
 * Todos os endpoints documentados no discord.food que não têm uma função própria em [Api].
 * Cada função devolve o JSON da resposta (JSONObject, JSONArray ou null em 204).
 * Corpos e consultas seguem a documentação de cada rota.
 */
object Endpoints {
    private fun e(s: String) = Rest.enc(s)
''')
    last = None
    for group, code in out_funcs:
        if group != last:
            f.write(f'\n    // ===================== {group} =====================\n')
            last = group
        f.write(code + '\n')
    f.write('}\n')
print(f'{len(out_funcs)} funções geradas de {len(docs)} endpoints')
