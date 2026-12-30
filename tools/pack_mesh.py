#!/usr/bin/env python3
"""
Packs an STL into Phorca's compact mesh format (.pbed: shared vertices on a 0.01 mm grid, 16-bit
coordinates), the same encoder as tools/gen_bed_assets.py. Used for the bundled 3DBenchy sample:

  tools/pack_mesh.py 3DBenchy.stl app/src/main/assets/samples/3DBenchy.pbed

3DBenchy.stl: the official single-part file from https://github.com/CreativeTools/3DBenchy
(Single-part/3DBenchy.stl, sha256 6ab57f1c3f8e86bc3cbd302c6fa6270acf06277c6335454e922419c25d42e97e),
CC0 1.0 since February 2025 (https://www.3dbenchy.com).
"""
import importlib.util
import os
import sys

spec = importlib.util.spec_from_file_location("gen_bed_assets", os.path.join(os.path.dirname(__file__), "gen_bed_assets.py"))
g = importlib.util.module_from_spec(spec)
spec.loader.exec_module(g)

tris = g.read_stl(sys.argv[1])
data, nv, nt = g.encode(tris)
with open(sys.argv[2], "wb") as f:
    f.write(data)
print(f"{len(tris)} triangles in, {nt} out, {nv} vertices, {len(data)} bytes")
