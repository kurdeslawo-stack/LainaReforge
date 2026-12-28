"""Run with python -m unittest discover -s forgepack -p test_seals.py."""
import json
from pathlib import Path
import struct
import unittest
import zipfile
import zlib

import seals


class SealsTest(unittest.TestCase):
    def test_overlay_matches_source(self):
        files = {}
        seals.install(files.__setitem__, 'laina_rezonans')
        with zipfile.ZipFile(Path(__file__).with_name('Pieczecie-26.3.zip')) as z:
            self.assertIsNone(z.testzip())
            self.assertEqual(set(z.namelist()),set(files)|{'pack.mcmeta'})
            for path, data in files.items():
                if isinstance(data,bytes):
                    # Compare decoded scanlines, independent of zlib version.
                    def unpack(blob):
                        self.assertEqual(blob[:8],b'\x89PNG\r\n\x1a\n')
                        self.assertEqual(struct.unpack('>II',blob[16:24]),(16,192))
                        size = int.from_bytes(blob[33:37],'big')
                        lines = zlib.decompress(blob[41:41+size])
                        self.assertEqual(len(lines),12*16*65)
                        self.assertNotEqual(lines[:1040],lines[1040:2080])
                        return lines
                    self.assertEqual(unpack(z.read(path)),unpack(data))
                else:
                    self.assertEqual(json.loads(z.read(path)),data)

    def test_model_references_and_bounds(self):
        files = {}
        seals.install(files.__setitem__, 'laina_rezonans')
        root = 'assets/laina_rezonans/'
        self.assertEqual(len(files),20)
        for key in seals.PALETTES:
            model = files[root+'items/'+key+'.json']['model']['model']
            self.assertEqual(model,'laina_rezonans:item/'+key)
            parts = files[root+'models/item/'+key+'.json']['elements']
            self.assertTrue(10 <= len(parts) <= 48)
            for part in parts:
                self.assertEqual(len(part['faces']),6)
                for low,high in zip(part['from'],part['to']):
                    self.assertTrue(0 <= low < high <= 16)
                self.assertIn(part.get('rotation',{}).get('angle',0),(-45,-22.5,0,22.5,45))
