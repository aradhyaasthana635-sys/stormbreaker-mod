import socket, struct, subprocess, time, re, sys, os
os.makedirs('run', exist_ok=True)
open('run/eula.txt','w').write('eula=true\n')
open('run/server.properties','w').write('enable-rcon=true\nrcon.password=ci\nrcon.port=25575\nonline-mode=false\nlevel-seed=1\n')
log=open('server.log','w')
server=subprocess.Popen(['gradle','runServer','--console=plain'],stdout=log,stderr=subprocess.STDOUT)
def done():
    return 'Done (' in open('server.log').read()
for _ in range(600):
    if done() or server.poll() is not None: break
    time.sleep(2)
ok=done()
if ok:
    time.sleep(3)
    s=socket.create_connection(('127.0.0.1',25575),timeout=120)
    def send(kind,body):
        data=struct.pack('<ii',1,kind)+body.encode()+b'\0\0'
        s.sendall(struct.pack('<i',len(data))+data)
        head=s.recv(4); size=struct.unpack('<i',head)[0]; buf=b''
        while len(buf)<size: buf+=s.recv(size-len(buf))
        return buf[8:-2].decode(errors='replace')
    send(3,'ci')
    for cmd in ['execute in stormbreaker:asgard run forceload add 0 0','forceload add 0 0','forceload add 0 0 127 31',
                'place template stormbreaker:mjolnir_site 0 100 0','place template stormbreaker:nidavellir_shrine 16 100 0',
                'locate structure stormbreaker:mjolnir_site','locate structure stormbreaker:nidavellir_shrine',
                'summon stormbreaker:thrown_weapon 0 120 0','place template stormbreaker:thanos_arena 40 100 0','place template stormbreaker:hela_arena 64 100 0','place template stormbreaker:loki_arena 88 100 0','place template stormbreaker:surtur_arena 112 100 0','locate structure stormbreaker:thanos_arena','locate structure stormbreaker:surtur_arena','loot spawn 0 120 0 loot stormbreaker:chests/asgard_vault','loot spawn 0 120 0 loot stormbreaker:chests/nidavellir','stop']:
        print('>',cmd,'=>',send(2,cmd)); time.sleep(2)
    server.wait(timeout=180)
else:
    server.kill()
text=open('server.log').read()
bad=[l for l in text.splitlines() if re.search(r'ERROR|Exception|Couldn.t (parse|load)|Failed to|Parsing error|Missing',l)]
print('STARTED' if ok else 'DID NOT START'); print('\n'.join(bad[:40]))
if not ok: print(text[-4000:])
sys.exit(0 if ok else 1)
