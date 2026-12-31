from pathlib import Path
import sys
import tempfile
import zipfile
sys.path.insert(0, str(Path(__file__).resolve().parents[1]/'tools'))
import ds_apk_check as a

identity={'android_version_code':192,'ds_version':'0.0.14-dev'}
badging="package: name='io.github.isaacrecomp.thorpreview' versionCode='192' versionName='0.0.14-dev' compileSdkVersion='34'\nnative-code: 'arm64-v8a'\n"
elf=b'\x7fELF\x02\x01'+bytes(12)+(183).to_bytes(2,'little')
base={n:elf if n.endswith('.so') else b'payload' for n in a.REQUIRED}
base.update({'assets/licenses/'+name:path.read_bytes() for name,path in a.NOTICES.items()})
base.update({'assets/licenses/'+name:b'NDK license fixture' for name in a.NDK_NOTICES})
with tempfile.TemporaryDirectory() as d:
    apk=Path(d)/'test.apk'
    def write(files):
        with zipfile.ZipFile(apk,'w') as z:
            for n,b in files.items(): z.writestr(n,b)
    write(base)
    assert a.inspect(apk,badging,identity)['status']=='package-check-passed'
    def reject(b):
        try: a.inspect(apk,b,identity)
        except ValueError: return
        raise AssertionError('bad APK accepted')
    for b in [badging.replace('192','193'),badging.replace('thorpreview','wrong'),badging.replace('arm64-v8a','x86'),badging+badging,badging.replace("native-code: 'arm64-v8a'",'')]: reject(b)
    for files in [dict(base,**{'lib/x86/bad.so':elf}),dict(base,**{'assets/Isaac.exe':b'bad'}),dict(base,**{'lib/arm64-v8a/libmain.so':bytes(20)}),{n:b for n,b in base.items() if n!='classes.dex'},dict(base,**{'../evil':b'x'})]:
        write(files);reject(badging)
    for name in (*a.NOTICES,*a.NDK_NOTICES):
        key='assets/licenses/'+name
        write({k:v for k,v in base.items() if k!=key})
        reject(badging)
        write({**base,key:b''})
        reject(badging)
    write({**base,'assets/licenses/PlutoVG.txt':b'wrong'})
    reject(badging)
    for name in (
        'res/mipmap-hdpi-v4/ic_launcher.png', 'res/mipmap/ic_launcher.png',
        '/absolute', 'C:/drive', 'assets/../secret', 'assets/./secret', 'a//b',
        'assets/.. /escape', 'assets\\secret', 'assets/new\nline',
        'assets/game.SWF.bak', 'assets/save.SOL.ds-bak3.tmp', 'save.sol.corrupt',
        'slot.recovery', 'profile.ds-candidates.tmp', 'user.ds-token.tmp',
        'steam-session-v1.enc.old', 'assets/ds-steam-metadata.tsv', 'private.JKS',
        'signing.p12', 'signing.pkcs12', 'private.key', '.env.local', 'local.properties',
        'isaac.ini', 'screenshot_1.bmp', 'assets/key.keystore/secret',
    ):
        write({**base, name:b'x'})
        reject(badging)
    link=zipfile.ZipInfo('assets/link')
    link.external_attr=0o120777 << 16
    write({**base, link:b'../../outside'})
    reject(badging)
    write({**base, 'assets/null_MARK':b'x'})
    apk.write_bytes(apk.read_bytes().replace(b'null_MARK', b'null\x00MARK'))
    reject(badging)
    write({**base, 'assets/':b'', 'META-INF/CERT.RSA':b'x', 'res/raw/solar.txt':b'x'})
    a.inspect(apk,badging,identity)
print('PASS: APK package/version, ARM64 ELF payload, library checks, excluded assets, launcher artwork and license notices')
