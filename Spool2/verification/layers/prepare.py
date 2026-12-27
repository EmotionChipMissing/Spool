"""Make a disposable Spool desktop interaction test using the pinned Moi SDK."""
from pathlib import Path
import json
import shutil

src = Path(__file__).resolve().parent
root = src.parents[1]
dst = root / ".local" / "LayerDemo"
dst.mkdir(parents=True, exist_ok=True)
for path in ("app", "assets", "shaders", "vendor", "tool", "tests"):
    shutil.copytree(root / path, dst / path, dirs_exist_ok=True)
for name in ("icon.png", "icon.ico", ".moi-version"):
    shutil.copy2(root / name, dst / name)
pkg = json.loads((root / "moi.json").read_text(encoding="utf-8"))
pkg.update(id="studio.spool.layertrial", name="Spool", executable="Spool")
pkg.pop("flavors", None)
(dst / "moi.json").write_text(json.dumps(pkg, indent=2) + "\n", encoding="utf-8")
shutil.copy2(src / "trial.moi", dst / "app/trial.moi")
shutil.copy2(src / "main.moi", dst / "main.moi")
tests = dst / "tests/screenshots/main.moi"
code = tests.read_text(encoding="utf-8").replace("  moi/view\n", "  moi/view\n  (open app/trial)\n", 1)
tests.write_text(code + "\n" + (src / "screen.inc").read_text(encoding="utf-8"), encoding="utf-8", newline="\n")
print(dst)
