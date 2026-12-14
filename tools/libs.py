#!/usr/bin/env python3
"""Library helpers for the Gradle-free build (2026-12-13, Play Billing subscriptions).

  libs.py prepare MAVEN_DIR LIBS_DIR
      Unpack the AARs and JARs that tools/fetch-libs.sh downloaded (named
      group__artifact__version.aar|jar) into LIBS_DIR:
        LIBS_DIR/jars.txt        class jars, one path a line (javac class path, d8 input)
        LIBS_DIR/res.txt         "package<TAB>res dir" for every AAR with resources
        LIBS_DIR/packages.txt    every AAR's manifest package (R classes are generated for these)
        LIBS_DIR/manifests.txt   every AAR's AndroidManifest.xml
        LIBS_DIR/libraries.txt   group:artifact:version of every library, for the docs and NOTICE

  libs.py merge-manifest APP_MANIFEST LIBS_DIR OUT_MANIFEST APPLICATION_ID
      Write OUT_MANIFEST: the app manifest plus the permissions, <queries> entries, application
      attributes and components that the libraries declare, with ${applicationId} filled in. This
      does by hand the part of Android's manifest merger that these libraries need.

No network. Standard library only.
"""

import os
import shutil
import sys
import xml.etree.ElementTree as ET
import zipfile

ANDROID = "http://schemas.android.com/apk/res/android"
TOOLS = "http://schemas.android.com/tools"
A_NAME = "{%s}name" % ANDROID

ET.register_namespace("android", ANDROID)
ET.register_namespace("tools", TOOLS)


def die(msg):
    sys.stderr.write("error: %s\n" % msg)
    sys.exit(1)


def coord(file_name):
    stem = file_name.rsplit(".", 1)[0]
    parts = stem.split("__")
    if len(parts) != 3:
        die("unexpected library file name %r (want group__artifact__version.ext)" % file_name)
    return parts


def safe_extract(zf, dest):
    root = os.path.realpath(dest)
    for info in zf.infolist():
        target = os.path.realpath(os.path.join(dest, info.filename))
        if target != root and not target.startswith(root + os.sep):
            die("unsafe path %r in %s" % (info.filename, zf.filename))
    zf.extractall(dest)


def manifest_package(path):
    try:
        return ET.parse(path).getroot().get("package") or ""
    except ET.ParseError as e:
        die("cannot read %s: %s" % (path, e))


def prepare(maven_dir, libs_dir):
    if not os.path.isdir(maven_dir):
        die("%s not found: run tools/fetch-libs.sh" % maven_dir)
    if os.path.isdir(libs_dir):
        shutil.rmtree(libs_dir)
    os.makedirs(libs_dir)
    jars, res, packages, manifests, libraries = [], [], [], [], []
    names = sorted(n for n in os.listdir(maven_dir) if n.endswith((".aar", ".jar")))
    if not names:
        die("no .aar or .jar files in %s" % maven_dir)
    for name in names:
        group, artifact, version = coord(name)
        libraries.append("%s:%s:%s" % (group, artifact, version))
        src = os.path.join(maven_dir, name)
        stem = name.rsplit(".", 1)[0]
        if name.endswith(".jar"):
            # 2026-12-14: the Gradle 'jar' view also hands back each AAR's classes as a .jar, so the
            # same classes reached d8 twice ("defined multiple times", CI #44). Skip a .jar that has
            # an .aar of the same name; that library's classes come from the AAR's classes.jar.
            if stem + ".aar" in names:
                libraries.pop()
                continue
            dst = os.path.join(libs_dir, "jars", name)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copyfile(src, dst)
            jars.append(dst)
            continue
        out = os.path.join(libs_dir, "aar", stem)
        os.makedirs(out)
        with zipfile.ZipFile(src) as zf:
            safe_extract(zf, out)
        classes = os.path.join(out, "classes.jar")
        if os.path.isfile(classes):
            jars.append(classes)
        libs = os.path.join(out, "libs")
        if os.path.isdir(libs):
            for j in sorted(os.listdir(libs)):
                if j.endswith(".jar"):
                    jars.append(os.path.join(libs, j))
        man = os.path.join(out, "AndroidManifest.xml")
        pkg = ""
        if os.path.isfile(man):
            manifests.append(man)
            pkg = manifest_package(man)
            if pkg:
                packages.append(pkg)
        res_dir = os.path.join(out, "res")
        if os.path.isdir(res_dir) and any(os.scandir(res_dir)):
            if not pkg:
                die("%s has resources but no manifest package" % name)
            res.append("%s\t%s" % (pkg, res_dir))
        for extra in ("jni", "assets"):
            d = os.path.join(out, extra)
            if os.path.isdir(d) and any(os.scandir(d)):
                print("warning: %s has %s/, which build-apk.sh does not package" % (name, extra))

    def write(fname, lines):
        with open(os.path.join(libs_dir, fname), "w", encoding="utf-8") as f:
            for line in lines:
                f.write(line + "\n")

    write("jars.txt", jars)
    write("res.txt", res)
    write("packages.txt", sorted(set(packages)))
    write("manifests.txt", manifests)
    write("libraries.txt", libraries)
    for lib in libraries:
        print("  " + lib)
    print("%d libraries, %d class jars, %d with resources" % (len(libraries), len(jars), len(res)))


def strip_tools(el):
    for k in list(el.attrib):
        if k.startswith("{%s}" % TOOLS):
            del el.attrib[k]
    for c in el:
        strip_tools(c)


def fill(el, app_id):
    for k, v in list(el.attrib.items()):
        if "${applicationId}" in v:
            el.set(k, v.replace("${applicationId}", app_id))
    for c in el:
        fill(c, app_id)


def key(el):
    return (el.tag, el.get(A_NAME))


def text_of(el):
    return ET.tostring(el, encoding="unicode")


def merge_children(dst, src):
    """Add src's child elements that dst lacks (same tag and android:name)."""
    have = {key(c) for c in dst}
    for c in src:
        if key(c) not in have:
            dst.append(c)
            have.add(key(c))


def merge_manifest(app_manifest, libs_dir, out_manifest, app_id):
    tree = ET.parse(app_manifest)
    root = tree.getroot()
    app = root.find("application")
    if app is None:
        die("%s has no <application>" % app_manifest)
    list_file = os.path.join(libs_dir, "manifests.txt")
    if not os.path.isfile(list_file):
        die("%s not found: run tools/fetch-libs.sh" % list_file)
    with open(list_file, encoding="utf-8") as f:
        lib_manifests = [l.strip() for l in f if l.strip()]

    min_sdk = None
    uses_sdk = root.find("uses-sdk")
    if uses_sdk is not None:
        min_sdk = uses_sdk.get("{%s}minSdkVersion" % ANDROID)

    added = 0
    for path in lib_manifests:
        lroot = ET.parse(path).getroot()
        strip_tools(lroot)
        fill(lroot, app_id)
        lsdk = lroot.find("uses-sdk")
        if lsdk is not None and min_sdk:
            lmin = lsdk.get("{%s}minSdkVersion" % ANDROID)
            if lmin and lmin.isdigit() and min_sdk.isdigit() and int(lmin) > int(min_sdk):
                die("%s needs minSdk %s, app has %s" % (path, lmin, min_sdk))
        for child in lroot:
            tag = child.tag
            if tag in ("uses-permission", "uses-permission-sdk-23", "permission", "uses-feature"):
                names = {c.get(A_NAME) for c in root.findall(tag)}
                if child.get(A_NAME) not in names:
                    # permissions and features go before <application>, like the app's own
                    root.insert(list(root).index(app), child)
                    added += 1
            elif tag == "queries":
                q = root.find("queries")
                if q is None:
                    q = ET.Element("queries")
                    root.insert(list(root).index(app), q)
                seen = {text_of(c) for c in q}
                for c in child:
                    if text_of(c) not in seen:
                        q.append(c)
                        seen.add(text_of(c))
                        added += 1
            elif tag == "application":
                for k, v in child.attrib.items():
                    if k not in app.attrib:
                        app.set(k, v)
                        added += 1
                existing = {key(c): c for c in app}
                for comp in child:
                    k = key(comp)
                    if k in existing:
                        merge_children(existing[k], comp)
                    else:
                        app.append(comp)
                        existing[k] = comp
                        added += 1
    if hasattr(ET, "indent"):
        ET.indent(tree, space="    ")
    tree.write(out_manifest, encoding="utf-8", xml_declaration=True)
    print("merged manifest: %d entries from %d libraries -> %s" % (added, len(lib_manifests), out_manifest))


def main(argv):
    if len(argv) == 4 and argv[1] == "prepare":
        prepare(argv[2], argv[3])
    elif len(argv) == 6 and argv[1] == "merge-manifest":
        merge_manifest(argv[2], argv[3], argv[4], argv[5])
    else:
        sys.stderr.write(__doc__)
        sys.exit(2)


if __name__ == "__main__":
    main(sys.argv)
