"""Offline Fabric build from populated Loom and Maven caches. JDK 25, Python 3.11+."""
from pathlib import Path
import os, json, zipfile, subprocess, sys, hashlib

ROOT = Path(__file__).resolve().parent
os.chdir(ROOT)
G = Path(os.environ.get("GRADLE_USER_HOME", Path.home()/".gradle"))/"caches"
LOOM = G/"fabric-loom"
WORK, DIST = ROOT/"work", ROOT/"dist"
VERSIONS = {"26.3": "0.19.5", "26.4": "0.20.1"}
PACKAGE = "fr.zazac1.customapi"
VERSION = "1.0.0-rc.2"

def lib(maven):
    g, a, v, *extra = maven.split(":")
    name = "-".join([a,v]+extra)+".jar"
    folder = G/"modules-2/files-2.1"/g/a/v
    path = next(folder.glob("*/"+name), None)
    if not path:
        raise FileNotFoundError(folder/name)
    return path

def deps(v):
    loader = VERSIONS[v]
    return [lib("net.fabricmc:fabric-loader:"+loader),lib("net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7"),
            lib("io.github.llamalad7:mixinextras-fabric:0.5.5")] + [
            lib("org.ow2.asm:asm"+suffix+":9.11") for suffix in ("","-analysis","-commons","-tree","-util")]

def client(v):
    libraries = json.loads((LOOM/v/"mojang_minecraft_info.json").read_bytes())["libraries"]
    return deps(v)+[LOOM/v/"minecraft-client.jar"]+[lib(x["name"]) for x in libraries
        if not x.get("rules") or x["name"].endswith(":natives-windows")]

def cp(paths):
    return os.pathsep.join(map(str, paths))

def compile_java(name, paths, files, release=25):
    target = WORK/name
    target.mkdir(exist_ok=True,parents=True)
    for old in target.rglob("*.class"):
        old.unlink()
    args = ["-encoding","UTF-8","--release",str(release),"-proc:none","-classpath",cp(paths) or str(target),"-d",str(target),*map(str,files)]
    argfile = WORK/(name+".args")
    argfile.write_text("\n".join('"'+s.replace("\\","/")+'"' for s in args),encoding="utf-8")
    subprocess.run(["javac","@"+str(argfile)],check=True)
    return target

def tree(path):
    return {f.relative_to(path).as_posix():f.read_bytes() for f in path.rglob("*") if f.is_file()}

def jar(path, content):
    path.parent.mkdir(exist_ok=True, parents=True)
    with zipfile.ZipFile(path, "w") as out:
        for name,data in sorted({**content, "LICENSE":Path("LICENSE").read_bytes()}.items()):
            out.writestr(zipfile.ZipInfo(name),data,compress_type=zipfile.ZIP_DEFLATED)
    print(hashlib.sha256(path.read_bytes()).hexdigest(), path.relative_to(ROOT), flush=True)

def build(v):
    tag = v.replace(".","")
    folders = [Path(m)/"src/main" for m in ("core","menu","fabric","fabric"+tag)]
    sources = [p for d in folders for p in (d/"java").rglob("*.java")]
    paths = client(v)
    target = compile_java("api"+tag, paths, sources)
    name = "customapi-"+VERSION+"+"+v
    resources = {k:b for d in folders for k,b in tree(d/"resources").items()}
    assert json.loads(resources["fabric.mod.json"])["version"] == VERSION+"+"+v
    jar(DIST/(name+".jar"), {**tree(target),**resources})
    jar(DIST/"sources"/(name+"-sources.jar"),{**{k:b for d in folders for k,b in tree(d/"java").items()},**resources})

def test():
    files = [p for folder in ("core","menu","tests") for p in Path(folder).rglob("*.java")]
    target = compile_java("tests", [], files, 17)
    subprocess.run(["java","-ea","-cp",target,"Checks"],check=True)

if __name__ == "__main__":
    if "--api" not in sys.argv:
        test()
    if "--test" not in sys.argv:
        for version in VERSIONS:
            build(version)
