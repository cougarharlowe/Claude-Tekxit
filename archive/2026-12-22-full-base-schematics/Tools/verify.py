"""Check a saved library against SHA256SUMS.txt, without importing project dependencies."""
from pathlib import Path
from hashlib import sha256
def verify():
    root=Path(__file__).resolve().parents[1]
    count=errors=0
    for line in (root/'SHA256SUMS.txt').read_text(encoding='utf8').splitlines():
        digest,name=line.split('  ',1)
        path=(root/name).resolve()
        if root not in path.parents or not path.is_file():
            print('Missing or out of scope',name)
            errors+=1
        elif sha256(path.read_bytes()).hexdigest()!=digest:
            print('Changed',name)
            errors+=1
        count+=1
    print(count,'listed files checked,',errors,'errors')
    return int(bool(errors) or count==0)
if __name__=='__main__':raise SystemExit(verify())
