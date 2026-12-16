import sys
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'tools'))
from ds_signing import verify
s='a1'*32
report='Verifies\nSigner #1 certificate SHA-256 digest: '+s+'\n'
assert verify(report,s.upper())==s and verify(report,None)==s
for r,e in [(report,'b2'*32),(report,'bad'),('',s),(report+report,s),(report.replace('#1','#2'),s)]:
    try: verify(r,e)
    except ValueError: pass
    else: raise AssertionError('Unsafe signing report accepted')
print('PASS: stable signer pin, certificate mismatch, malformed and multiple signer rejection')
