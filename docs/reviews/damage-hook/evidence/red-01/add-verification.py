from pathlib import Path
import hashlib
import re

root = Path(r"E:/codex/Psi-1.7.10")
cache = Path(r"C:/Users/Caelia/.gradle/caches/modules-2/files-2.1")
items = [
    ("org.codehaus.mojo", "animal-sniffer-annotations", "1.14", ["pom", "jar"]),
    ("org.codehaus.mojo", "animal-sniffer-parent", "1.14", ["pom"]),
    ("org.ow2.asm", "asm-debug-all", "5.0.4", ["pom", "jar"]),
    ("org.ow2.asm", "asm-parent", "5.0.4", ["pom"]),
    ("org.checkerframework", "checker-compat-qual", "2.0.0", ["pom", "jar"]),
    ("org.codehaus", "codehaus-parent", "4", ["pom"]),
    ("com.google.guava", "guava", "24.1.1-jre", ["pom", "jar"]),
    ("com.google.guava", "guava-parent", "24.1.1-jre", ["pom"]),
    ("com.google.j2objc", "j2objc-annotations", "1.1", ["pom", "jar"]),
    ("org.codehaus.mojo", "mojo-parent", "34", ["pom"]),
]
path = root / "gradle/verification-metadata.xml"
data = path.read_bytes()
newline = b"\r\n" if b"\r\n" in data else b"\n"
blocks = []
for group, name, version, extensions in items:
    if re.search(rb'<component group="' + re.escape(group.encode()) + rb'" name="' + re.escape(name.encode()) + rb'" version="' + re.escape(version.encode()) + rb'">', data):
        raise RuntimeError(f"Existing component requires manual review: {group}:{name}:{version}")
    lines = [f'      <component group="{group}" name="{name}" version="{version}">']
    for ext in extensions:
        artifact = f"{name}-{version}.{ext}"
        matches = list((cache / group / name / version).glob(f"*/{artifact}"))
        if len(matches) != 1:
            raise RuntimeError(f"Expected one cached artifact for {group}:{name}:{version}:{artifact}; found {matches}")
        digest = hashlib.sha256(matches[0].read_bytes()).hexdigest()
        lines.extend([f'         <artifact name="{artifact}">', f'            <sha256 value="{digest}" origin="Gradle verified local dependency cache"/>', '         </artifact>'])
    lines.append('      </component>')
    blocks.append(newline.join(line.encode() for line in lines) + newline)
marker = b"   </components>"
if data.count(marker) != 1:
    raise RuntimeError("Unexpected verification metadata structure")
path.write_bytes(data.replace(marker, b"".join(blocks) + marker))
data = path.read_bytes()
artifact = "jsr305-1.3.9.jar"
matches = list((cache / "com.google.code.findbugs" / "jsr305" / "1.3.9").glob(f"*/{artifact}"))
if len(matches) != 1:
    raise RuntimeError(f"Expected one cached artifact for {artifact}; found {matches}")
digest = hashlib.sha256(matches[0].read_bytes()).hexdigest()
line = newline.join(line.encode() for line in [
    f'         <artifact name="{artifact}">',
    f'            <sha256 value="{digest}" origin="Gradle verified local dependency cache"/>',
    '         </artifact>',
]) + newline
start = b'      <component group="com.google.code.findbugs" name="jsr305" version="1.3.9">'
pos = data.index(start)
end = data.index(b'      </component>', pos)
path.write_bytes(data[:end] + line + data[end:])
