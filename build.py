from pathlib import Path
import zipfile,subprocess
r=Path('work/smp39');base=Path('output/TPoD-SMP-Core-1.0.38.jar');out=Path('output/TPoD-SMP-Core-1.0.39.jar')
jdk=next(Path('work/jdk').glob('zulu*'));cp=Path('work/smp36/classpath.txt').read_text().replace('output/TPoD-SMP-Core-1.0.35.jar',str(base))
subprocess.run([str(jdk/'bin/javac'),'--release','25','-encoding','UTF-8','-cp',cp,'-d',str(r/'classes'),*[str(p) for p in (r/'src').glob('*.java')]],check=True)
with zipfile.ZipFile(base) as old:
 updates={str(p.relative_to(r/'classes')):p.read_bytes() for p in (r/'classes').rglob('*.class')}
 updates['plugin.yml']=old.read('plugin.yml').replace(b'version: 1.0.38',b'version: 1.0.39',1).replace(b'commands:\n',b'commands:\n  chatcolors:\n    description: Zeigt Chatfarben und Formatierungen.\n    usage: /chatcolors\n',1)
 updates['config.yml']=old.read('config.yml').replace(b'ef1be56d27dc513d7723ee8fe7faa782d24fc5a0',b'51c8d4252dded5e5c888ec464ba0d1203565028e')
 for p in (r/'src').glob('*.java'):updates['META-INF/tpod-smp-source/'+p.name]=p.read_bytes()
 with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
  for n in old.namelist():z.writestr(n,updates.pop(n,old.read(n)))
  for n,b in updates.items():z.writestr(n,b)
print(out)
