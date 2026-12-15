# 2026-12-15: heuristic scan for hard-coded UI text in java/ (localization branch). Usage: python3 -I scan-hardcoded-strings.py java [out.json]
import re, os, sys, collections, json
root = sys.argv[1]
lit = re.compile(r'"((?:[^"\\]|\\.)*)"')
skip_ctx = re.compile(r'(Log\.[dwie]|KokerLog\.|TAG\s*=|getString\(|putString|getBoolean|putBoolean|getInt|putInt|getLong|putLong|optString|optInt|optBoolean|optJSON|getJSON|\.put\(|\.has\(|setAction|Intent\(|equals\(|startsWith|endsWith|contains\(|split\(|replace|matches|Pattern|parse|format\(Locale|https?://|setPackage|getSystemService|createFromAsset|Typeface\.create|setRequestProperty|addHeader|\.query|Uri\.|MIME|mime|"application/|"audio/|"image/|"text/|throw new|Exception\()')
looks_ui = re.compile(r'[A-Za-z]{2,}')
out = collections.defaultdict(list)
for dp, dn, fn in os.walk(root):
    for f in fn:
        if not f.endswith('.java'): continue
        p = os.path.join(dp, f)
        for n, line in enumerate(open(p, encoding='utf-8'), 1):
            s = line.strip()
            if s.startswith('//') or s.startswith('*') or s.startswith('/*'): continue
            code = re.sub(r'\s//\s.*$', '', line)
            if skip_ctx.search(code): continue
            for m in lit.finditer(code):
                t = m.group(1)
                if not looks_ui.search(t): continue
                if re.fullmatch(r'[a-z0-9_.\-/:]+', t): continue   # keys, ids, paths
                if re.fullmatch(r'[A-Z0-9_]+', t) and len(t) > 12: continue
                if t.startswith(('com.', 'android.', 'http', '#')): continue
                if '%' in t and not re.search(r'[a-z]{3}', t): continue
                if re.match(r'^M[\d .\-LCZHVQ]+', t): continue          # SVG path data
                if re.fullmatch(r'[a-z]+[A-Z][A-Za-z0-9]*', t): continue  # camelCase keys
                if re.fullmatch(r'yyyy.*', t): continue                   # date patterns
                out[os.path.relpath(p, root)].append((n, t))
tot = sum(len(v) for v in out.values())
print("candidate hard-coded UI strings:", tot, "in", len(out), "files")
for f, v in sorted(out.items(), key=lambda kv: -len(kv[1])):
    print(f"{len(v):4d}  {f}")
json.dump({k: v for k, v in out.items()}, open(sys.argv[2] if len(sys.argv) > 2 else 'scan.json', 'w'), indent=1, ensure_ascii=False)
