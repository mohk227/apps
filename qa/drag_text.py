#!/usr/bin/env python3
"""Long-press the first element whose text/desc contains the target, then drag to (tx, ty)."""
import re
import subprocess
import sys

target = sys.argv[1]
tx = int(sys.argv[2])
ty = int(sys.argv[3])
hold = sys.argv[4] if len(sys.argv) > 4 else "2200"

subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml"], capture_output=True)
xml = subprocess.run(["adb", "shell", "cat", "/sdcard/ui.xml"], capture_output=True, text=True).stdout
pattern = re.compile(r'(?:text|content-desc)="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
for m in pattern.finditer(xml):
    if target in m.group(1):
        x = (int(m.group(2)) + int(m.group(4))) // 2
        y = (int(m.group(3)) + int(m.group(5))) // 2
        subprocess.run(["adb", "shell", "input", "swipe", str(x), str(y), str(tx), str(ty), hold])
        print("dragged", target, x, y, "->", tx, ty)
        sys.exit(0)
print("not found:", target)
sys.exit(1)
