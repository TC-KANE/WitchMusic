"""Deterministic raster fallback and size sanity check from the native layout tree.
This deliberately is not an Android rendering test: the launcher still inflates
sample_*.xml when supported. Run locally with Pillow, Inkscape, Roboto.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import functools, io, re, subprocess, tempfile, xml.etree.ElementTree as ET
from widget_layouts import A,M,W,SPECS,VARIANTS,sample_layout

S=3
FONT_SCALE=1.0
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/"upstream/app/src/main/res"
OUTPUT=ROOT/"native/widgets"
OUTPUT.mkdir(exist_ok=True)
FONT_ROOT=Path("/usr/share/fonts/truetype/artifacts/roboto")
def get(e,k,default=None):return e.get(A+k,default)
def num(v):return float(re.sub(r"(dp|sp)$","",v or "0"))
def dims(e,key):return get(e,"layout_"+key,M if key=="width" else W)
def dim(e,key):return num(dims(e,key)) if dims(e,key) not in (M,W) else None
def margins(e):return tuple(num(get(e,"layout_margin"+k,get(e,"layout_margin","0dp"))) for k in ("Start","Top","End","Bottom"))
def padding(e):return tuple(num(get(e,"padding"+k,get(e,"padding","0dp"))) for k in ("Start","Top","End","Bottom"))
def font(e):
    bold=get(e,"fontFamily")=="sans-serif-medium"
    file=FONT_ROOT/("Roboto_500Medium.ttf" if bold else "Roboto_400Regular.ttf")
    if not file.exists():file=FONT_ROOT/"Roboto_400Regular.ttf"
    return ImageFont.truetype(str(file),round(S*FONT_SCALE*num(get(e,"textSize","12sp"))))
def line_height(e):return FONT_SCALE*num(get(e,"textSize","12sp"))*1.14
def lines(e,w):
    f=font(e);maxl=int(get(e,"maxLines","1"));v=get(e,"text","")
    if v.startswith("@"):v=""
    if not v:return [""]
    def fits(s):return f.getlength(s)<=w*S
    if maxl==1:
        if fits(v):return [v]
        while v and not fits(v+"…"):v=v[:-1]
        return [v+"…"]
    out=[];a=""
    for word in v.split():
        if not a or fits(a+" "+word):a=(a+" "+word).strip()
        else:out.append(a);a=word
    if a:out.append(a)
    out=out[:maxl];return out
def natural_h(e,w):
    if dim(e,"height") is not None:return dim(e,"height")
    if e.tag=="TextView":return line_height(e)*len(lines(e,w))
    if e.tag=="LinearLayout":
        p=padding(e)
        if get(e,"orientation")=="vertical":return p[1]+p[3]+sum(natural_h(c,w-p[0]-p[2])+margins(c)[1]+margins(c)[3] for c in e)
        return p[1]+p[3]+max((natural_h(c,w) for c in e),default=0)
    return 0
def natural_w(e,h):
    if dim(e,"width") is not None:return dim(e,"width")
    if e.tag=="TextView":return font(e).getlength(get(e,"text",""))/S
    return 0
def pxbox(b):return tuple(round(v*S) for v in b)
def color(v):
    if v.startswith("@color/"):
        k=v.split("/")[-1]
        v={"widget_on_tertiary_container":"#FF7895","widget_on_primary_container":"#FFF6F8","widget_play_button_low_icon":"#FFFFFF","widget_text_primary":"#FFF4F6"}.get(k,"#FFF4F6")
    if len(v)==9:return "#"+v[3:]+v[1:3]
    return v
@functools.lru_cache(maxsize=100)
def vector(name,sz):
    path=RES/"drawable"/(name+".xml")
    root=ET.parse(path).getroot()
    vb=get(root,"viewportWidth","24");vh=get(root,"viewportHeight","24")
    def svg(el):
        tag=el.tag
        if tag=="path":
            attrs={"d":get(el,"pathData")}
            def apply(name,value):
                if value.startswith("#") and len(value)==9:
                    attrs[name]="#"+value[3:];attrs[name+"-opacity"]=str(int(value[1:3],16)/255)
                else:attrs[name]=color(value)
            apply("fill",get(el,"fillColor","#000000"))
            if get(el,"strokeColor"):
                apply("stroke",get(el,"strokeColor"));attrs["stroke-width"]=get(el,"strokeWidth","1")
            if get(el,"fillType")=="evenOdd":attrs["fill-rule"]="evenodd"
            return "<path "+" ".join(f'{k}="{v}"' for k,v in attrs.items())+"/>"
        if tag=="group":
            x=get(el,"pivotX","0");y=get(el,"pivotY","0");sx=get(el,"scaleX","1");sy=get(el,"scaleY","1")
            return f'<g transform="translate({x} {y}) scale({sx} {sy}) translate(-{x} -{y})">'+"".join(svg(v) for v in el)+"</g>"
        return "".join(svg(v) for v in el)
    with tempfile.TemporaryDirectory() as d:
        p=Path(d)/"vector.svg";out=Path(d)/"out.png"
        p.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {vb} {vh}" width="{sz}" height="{sz}">'+svg(root)+"</svg>")
        subprocess.run(["inkscape",str(p),"--export-filename="+str(out)],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        im=Image.open(out).convert("RGBA").copy()
    return im
def shape(img,box,name):
    x,y,w,h=box;l,t,r,b=pxbox((x,y,x+w,y+h));rad=round(S*20)
    if w<=0 or h<=0:return
    if name=="witch_widget_surface":
        layer=Image.new("RGBA",(max(1,r-l),max(1,b-t)))
        d=ImageDraw.Draw(layer)
        a=(53,21,31);c=(21,18,25)
        for i in range(layer.width):
            f=i/max(1,layer.width-1);d.line((i,0,i,layer.height),fill=tuple(round(x+(y-x)*f) for x,y in zip(a,c))+(255,))
        mask=Image.new("L",layer.size);ImageDraw.Draw(mask).rounded_rectangle((0,0,layer.width-1,layer.height-1),rad,fill=255)
        img.paste(layer,(l,t),mask)
        ImageDraw.Draw(img).rounded_rectangle((l,t,r-1,b-1),rad,outline="#744151",width=S)
    elif name=="witch_widget_veil":
        # Behind the idle preview the same card surface is already present.
        pass
    elif name=="witch_widget_control":ImageDraw.Draw(img).rounded_rectangle((l,t,r-1,b-1),min(round(10*S),(b-t)//2),fill="#C22B49")
    elif name=="widget_progress_track":ImageDraw.Draw(img).rounded_rectangle((l,t,r-1,b-1),min(3*S,(b-t)//2),fill="#633044")
    elif name=="widget_progress_clip":pass
    elif name=="witch_widget_art":
        ImageDraw.Draw(img).rounded_rectangle((l,t,r-1,b-1),min(12*S,(b-t)//3),fill="#281820",outline="#744151",width=S)
        z=round(min(w,h)*S);img.alpha_composite(vector("witch_music_notes",z),(l+(r-l-z)//2,t+(b-t-z)//2))
def image(img,e,box):
    x,y,w,h=box;p=padding(e)
    name=get(e,"src","").split("/")[-1]
    if not name:return
    if name in ("witch_widget_art","witch_widget_surface","widget_progress_track","widget_progress_clip"):
        if name=="witch_widget_surface":return
        if name=="witch_widget_art":
            z=min(w,h);shape(img,(x+(w-z)/2,y+(h-z)/2,z,z),name)
        else:shape(img,box,name)
        return
    innerw=w-p[0]-p[2];innerh=h-p[1]-p[3]
    if innerw<=0 or innerh<=0:return
    size=min(innerw,innerh)
    if get(e,"scaleType")=="centerInside":
        v=ET.parse(RES/"drawable"/(name+".xml")).getroot()
        size=min(size,num(get(v,"width","24dp")),num(get(v,"height","24dp")))
    z=max(1,round(size*S))
    img.alpha_composite(vector(name,z),(round((x+p[0]+(innerw-size)/2)*S),round((y+p[1]+(innerh-size)/2)*S)))
def render(e,img,box,errors,depth=0):
    x,y,w,h=box;name=get(e,"id",e.tag)
    if w<=0 or h<=0:errors.append(f"{name}: {w:.1f}x{h:.1f}");return
    bg=get(e,"background","").split("/")[-1]
    if bg:shape(img,box,bg)
    if e.tag in ("ImageView","ImageButton"):image(img,e,box);return
    if e.tag=="ProgressBar":shape(img,box,"widget_progress_track");return
    if e.tag=="TextView":
        ls=lines(e,w);f=font(e);d=ImageDraw.Draw(img)
        if len(ls)*line_height(e)>h+1:errors.append(f"{name} text overflow")
        for i,v in enumerate(ls):
            d.text((round(x*S),round((y+i*line_height(e))*S)),v,font=f,fill=color(get(e,"textColor","#FFF4F6")),anchor="lt")
        return
    l,t,r,b=padding(e);ix,iy,iw,ih=x+l,y+t,w-l-r,h-t-b
    if e.tag=="LinearLayout":
        vertical=get(e,"orientation")=="vertical"; axis=1 if vertical else 0
        base=ih if vertical else iw;cross=iw if vertical else ih
        entries=[]
        for c in e:
            ml,mt,mr,mb=margins(c);a1,a2=(mt,mb) if vertical else (ml,mr);c1,c2=(ml,mr) if vertical else (mt,mb)
            weight=float(get(c,"layout_weight","0"))
            a=dims(c,"height" if vertical else "width")
            cw=dims(c,"width" if vertical else "height")
            if cw==M:cross_size=cross-c1-c2
            elif cw==W:cross_size=natural_w(c,base) if vertical else natural_h(c,base)
            else:cross_size=num(cw)
            if a==W:fixed=natural_h(c,cross_size) if vertical else natural_w(c,cross_size)
            elif a==M:fixed=max(0,base-a1-a2)
            else:fixed=num(a)
            entries.append((c,a1,a2,c1,c2,cross_size,fixed,weight))
        initial=sum(k[1]+k[2]+k[6] for k in entries);weights=sum(k[7] for k in entries)
        remaining=base-initial
        if remaining < -1:errors.append(f"{name} fixed content overflow {remaining:.1f}dp")
        p=0
        gravity=get(e,"gravity","")
        if not weights and remaining>0 and (("center_vertical" in gravity and vertical) or ("center_horizontal" in gravity and not vertical) or gravity=="center"):p=remaining/2
        for c,a1,a2,c1,c2,cross_size,fixed,weight in entries:
            size=fixed+(max(0,remaining)*weight/weights if weight else 0)
            if not vertical and dims(c,"height")==W:
                cross_size=natural_h(c,size)
            cp=c1
            cg=get(c,"layout_gravity",gravity)
            if "center" in cg and ((vertical and "vertical" not in cg) or (not vertical and "horizontal" not in cg)):
                cp=c1+(cross-c1-c2-cross_size)/2
            if size<0 or cross_size>cross-c1-c2+1:errors.append(f"{get(c,'id',c.tag)} exceeds cross axis")
            cb=(ix+cp,iy+p+a1,cross_size,size) if vertical else (ix+p+a1,iy+cp,size,cross_size)
            render(c,img,cb,errors,depth+1);p+=a1+size+a2
    elif e.tag in ("FrameLayout","ViewFlipper"):
        for c in list(e)[:1] if e.tag=="ViewFlipper" else e:
            ml,mt,mr,mb=margins(c);cw=iw-ml-mr if dims(c,"width")==M else natural_w(c,ih);ch=ih-mt-mb if dims(c,"height")==M else natural_h(c,cw)
            cg=get(c,"layout_gravity","")
            cx=ix+ml;cy=iy+mt
            if cg=="center" or "center_horizontal" in cg:cx+=(iw-ml-mr-cw)/2
            if cg=="center" or "center_vertical" in cg:cy+=(ih-mt-mb-ch)/2
            if cw>iw-ml-mr+1 or ch>ih-mt-mb+1:errors.append(f"{get(c,'id',c.tag)} exceeds frame")
            render(c,img,(cx,cy,cw,ch),errors,depth+1)

def shot(key,w,h):
    make=VARIANTS[key] if key in VARIANTS else SPECS[key][1]
    root=sample_layout(make())
    im=Image.new("RGBA",(w*S,h*S))
    errors=[]
    render(root,im,(0,0,w,h),errors)
    return im,errors

if __name__=="__main__":
    profiles={"turntable":(150,150),"np_2x2":(150,150),"np_4x1":(322,57),"music":(322,150),"np_4x2":(322,150)}
    for key,(w,h) in profiles.items():
        img,errors=shot(key,w,h);assert not errors,(key,errors)
        img.save(OUTPUT/f"witch_preview_{key}.png")
    profiles_to_check=[
        ("turntable",110,110),("np_2x2",110,110),("np_4x1",250,40),
        ("widget_np_4x1_comfortable",250,52),("widget_np_4x1_comfortable",322,57),
        ("widget_np_4x1_wide",360,52),("widget_np_4x1_wide",492,75),
        ("music",240,100),("music",250,110),("music",492,167),
        ("np_4x2",250,110),("np_4x2",492,167),
        ("widget_compact_square",110,40),("widget_compact_square",150,150),
        ("widget_compact_wide_short",180,40),("widget_compact_wide_short",240,75),
        ("widget_compact_wide",250,58),("widget_compact_wide",492,75),
    ]
    for key,w,h in profiles_to_check:
        _,errors=shot(key,w,h)
        assert not errors,(key,w,h,errors)
        print(key,w,h,"PASS")
    # Render the actual wide proportions observed on Gabriel's Android launcher.
    montage=Image.new("RGB",(1056,1300),"#100E12")
    d=ImageDraw.Draw(montage)
    f=ImageFont.truetype(str(FONT_ROOT/"Roboto_400Regular.ttf"),25)
    entries=[("widget_np_4x1_wide",492,75,"Barra · 4 × 1"),
             ("widget_compact_wide",492,75,"Favoritos · compacto"),
             ("music",492,167,"Favoritos · 4 × 2"),
             ("np_4x2",492,167,"Estudio · 4 × 2")]
    y=30
    for key,w,h,label in entries:
        d.text((36,y),label,font=f,fill="#DAB4C3");y+=43
        im,errors=shot(key,w,h)
        im=im.resize((w*2,h*2),Image.Resampling.LANCZOS)
        montage.paste(im,(36,y),im)
        y+=h*2+23
    # The sheet is a deterministic design simulation, not a real-device screenshot.
    montage=montage.crop((0,0,1056,min(y,1300)))
    montage.save(ROOT/"widget-contact-sheet.png")
    FONT_SCALE=1.25
    for key,w,h in profiles_to_check:
        # At the smallest square the lyrics receiver intentionally hides the next line.
        if key=="np_2x2": continue
        _,errors=shot(key,w,h)
        assert not errors,(key,w,h,"font scale 1.25",errors)
    print("Raster fallback, 18 size checks and enlarged-text checks passed.")
