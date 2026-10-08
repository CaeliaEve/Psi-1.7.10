import mmap, struct, collections, pathlib
p = pathlib.Path(__file__).parent
f = open(p / 'worker.hprof', 'rb'); m = mmap.mmap(f.fileno(), 0, access=mmap.ACCESS_READ)
pos = m.find(b'\0') + 1
idsize = struct.unpack_from('>I', m, pos)[0]; pos += 12
def u1():
    global pos
    v=m[pos];pos+=1;return v
def u2():
    global pos
    v=struct.unpack_from('>H',m,pos)[0];pos+=2;return v
def u4():
    global pos
    v=struct.unpack_from('>I',m,pos)[0];pos+=4;return v
def uid():
    global pos
    v=int.from_bytes(m[pos:pos+idsize],'big');pos+=idsize;return v
sizes={2:idsize,4:1,5:2,6:4,7:8,8:1,9:2,10:4,11:8}
def val(t):
    global pos
    v=int.from_bytes(m[pos:pos+sizes[t]],'big');pos+=sizes[t];return v
strings={};names={};classes={};objects={};roots={}
while pos<len(m):
    tag=u1();u4();n=u4();end=pos+n
    if tag==1:
        ident=uid();strings[ident]=m[pos:end].decode('utf8','replace')
    elif tag==2:
        u4();ident=uid();u4();names[ident]=uid()
    elif tag in (0x0c,0x1c):
        while pos<end:
            st=u1()
            if st in (0xff,0x05,0x07,0x89,0x8a,0x8b,0x8c,0x8d,0x90): roots[uid()]=f'root-{st:02x}'
            elif st==0x01: ident=uid();uid();roots[ident]='JNI global'
            elif st in (0x02,0x03,0x08,0x8e): ident=uid();u4();u4();roots[ident]=f'root-{st:02x}'
            elif st in (0x04,0x06): ident=uid();u4();roots[ident]=f'root-{st:02x}'
            elif st==0x20:
                ident=uid();u4();sup=uid();loader=uid();uid();uid();uid();uid();size=u4()
                for _ in range(u2()):u2();val(u1())
                static=[]
                for _ in range(u2()):
                    name=uid();typ=u1();value=val(typ)
                    if typ==2:static.append((name,value))
                fields=[(uid(),u1()) for _ in range(u2())]
                classes[ident]=(sup,loader,static,fields,size)
                objects[ident]=('class',ident,0,0)
            elif st==0x21:
                ident=uid();u4();cls=uid();length=u4();objects[ident]=('instance',cls,pos,length);pos+=length
            elif st==0x22:
                ident=uid();u4();count=u4();cls=uid();objects[ident]=('array',cls,pos,count);pos+=count*idsize
            elif st==0x23:
                ident=uid();u4();count=u4();typ=u1();objects[ident]=('primitive',typ,pos,count);pos+=count*sizes[typ]
            else:raise ValueError((hex(st),pos))
    pos=end
names={k:strings.get(v,'?') for k,v in names.items()}
def typename(ident):
    o=objects.get(ident)
    return names.get(o[1],str(o[1])) if o else '?'
layouts={}
def layout(cls):
    if cls not in layouts:
        c=classes.get(cls)
        layouts[cls]=([(strings.get(n,'?'),t) for n,t in c[3]]+layout(c[0])) if c else []
    return layouts[cls]
def refs(ident):
    o=objects.get(ident)
    if not o:return
    kind,cls,start,count=o
    if kind=='class':
        c=classes[ident]
        yield c[0],'superclass';yield c[1],'classloader'
        for n,v in c[2]:yield v,'static '+strings.get(n,'?')
    elif kind=='instance':
        yield cls,'class'
        cursor=start
        for name,t in layout(cls):
            if t==2 and name!='referent': yield int.from_bytes(m[cursor:cursor+idsize],'big'),name
            cursor+=sizes[t]
    elif kind=='array':
        yield cls,'class'
        for i in range(count):yield int.from_bytes(m[start+i*idsize:start+(i+1)*idsize],'big'),f'[{i}]'
targets={i for i,o in objects.items() if o[0]=='instance' and names.get(o[1])=='net/minecraft/launchwrapper/LaunchClassLoader'}
print('loader instances',len(targets),'heap objects',len(objects),'roots',len(roots))
seen={i:(None,r) for i,r in roots.items()};q=collections.deque(roots);found=set()
while q and found!=targets:
    x=q.popleft()
    if x in targets:
        found.add(x);path=[];cur=x
        while cur is not None:
            prev,label=seen[cur];path.append(f'{label} -> {typename(cur)} @{cur:x}');cur=prev
        print('\n'.join(reversed(path)));print()
    for y,label in refs(x):
        if y and y not in seen:seen[y]=(x,label);q.append(y)
print('found via strong graph',len(found))
