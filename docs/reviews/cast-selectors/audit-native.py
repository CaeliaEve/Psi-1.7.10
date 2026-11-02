"""Check native regression XML and actual packaged damage-loading metadata."""
import hashlib
import json
from pathlib import Path
import struct
import sys
import xml.etree.ElementTree as ET
import zipfile

root = Path("E:/codex/Psi-1.7.10")
space = root / ".superpowers/sdd/2026-10-30-psi-legacy-cast-selectors"
run_name = sys.argv[1] if len(sys.argv) > 1 else "controller-full"
assert Path(run_name).name == run_name, run_name
run = space / "evidence" / run_name
checks = []
for name, count in (
    ("PsiDamageHookTest", 1),
    ("ManifestPsiDamageHookTest", 1),
    ("PsiEnergyNetworkTest", 7),
    ("PsiCADMemoryTest", 2),
    ("VectorMinecraftAdapterTest", 1),
    ("PsiCastSelectorsTest", 5),
):
    file = run / "xml" / f"TEST-vazkii.psi.common.legacy.player.{name}.xml"
    suite = ET.parse(file).getroot()
    assert int(suite.get("tests")) == count, name
    for key in ("failures", "errors", "skipped"):
        assert int(suite.get(key)) == 0, (name, key)
    text = "\n".join(suite.itertext())
    mixing = "Mixing EntityPlayerDamageMixin from mixins.psi.json into net.minecraft.entity.player.EntityPlayer"
    if name in ("PsiDamageHookTest", "ManifestPsiDamageHookTest"):
        assert text.count(mixing) == 1, name
        assert "PSI_EARLY_MIXINS [EntityPlayerDamageMixin]" in text, name
    checks.append(dict(
        suite=name,
        tests=count,
        sha256=hashlib.sha256(file.read_bytes()).hexdigest(),
        native_damage_mixin_applications=text.count(mixing),
        test_names=[case.get("name") for case in suite.findall("testcase")],
    ))

jar_path = root / "build/libs/psi-1.7.10-0.1.0-foundation.jar"
with zipfile.ZipFile(jar_path) as jar:
    for name in ("META-INF/MANIFEST.MF", "mixins.psi.json", "mixins.psi.refmap.json"):
        assert jar.namelist().count(name) == 1, name
    manifest = dict(
        line.split(": ", 1)
        for line in jar.read("META-INF/MANIFEST.MF").decode().replace("\r", "").splitlines()
        if ": " in line
    )
    for key, value in (
        ("FMLCorePlugin", "vazkii.psi.common.legacy.loading.PsiEarlyMixinLoader"),
        ("FMLCorePluginContainsFMLMod", "true"),
        ("MixinConfigs", "mixins.psi.json"),
        ("TweakClass", "org.spongepowered.asm.launch.MixinTweaker"),
    ):
        assert manifest[key] == value, (key, manifest)
    config = json.loads(jar.read("mixins.psi.json"))
    assert config["required"] is True
    assert config["mixins"] == ["EntityPlayerDamageMixin"]
    assert config["package"] == "vazkii.psi.mixins"
    assert config["target"] == "@env(PREINIT)"
    assert config["compatibilityLevel"] == "JAVA_8"
    assert config["injectors"]["defaultRequire"] == 1
    assert config["refmap"] == "mixins.psi.refmap.json"
    refmap = json.loads(jar.read(config["refmap"]))
    expected = {
        "Lnet/minecraft/entity/player/EntityPlayer;getAbsorptionAmount()F":
            "Lnet/minecraft/entity/player/EntityPlayer;func_110139_bj()F",
        "damageEntity(Lnet/minecraft/util/DamageSource;F)V":
            "Lnet/minecraft/entity/player/EntityPlayer;func_70665_d(Lnet/minecraft/util/DamageSource;F)V",
    }
    key = "vazkii/psi/mixins/EntityPlayerDamageMixin"
    assert refmap["mappings"][key] == expected
    assert refmap["data"]["searge"][key] == expected

fixtures = []
for file in sorted((root / "build/classes/java/legacyForgeFixtures").rglob("*.class")):
    major = struct.unpack_from(">H", file.read_bytes(), 6)[0]
    assert major == 52, (file, major)
    fixtures.append(file.relative_to(root).as_posix())
assert fixtures
assert "build/classes/java/legacyForgeFixtures/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.class" in fixtures
record = dict(
    native_suites=checks,
    manifest=manifest,
    config=config,
    refmap=refmap,
    release8_fixture_classes=fixtures,
)
output_name = sys.argv[2] if len(sys.argv) > 2 else "native-artifact-audit.json"
assert Path(output_name).name == output_name and output_name.endswith(".json"), output_name
output = space / "evidence/controller" / output_name
assert not output.exists(), output
output.write_text(json.dumps(record, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(f"Native regression suites: {len(checks)}; both loading orders apply exactly one damage Mixin")
print(f"Actual JAR manifest/config/refmap checked; {len(fixtures)} native fixture classes major52")
