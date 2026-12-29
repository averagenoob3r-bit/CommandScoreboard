#!/usr/bin/env python3
"""Render a 180-second procedural pixel-art CommandSMP trailer."""
from PIL import Image, ImageDraw, ImageFont
import numpy as np, imageio.v2 as imageio, math, os, subprocess, wave
W,H,FPS,DURATION=960,540,15,180
OUT="output"; os.makedirs(OUT,exist_ok=True)
def font(n,b=False):
 p="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if b else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
 return ImageFont.truetype(p,n) if os.path.exists(p) else ImageFont.load_default()
SM,MD,BG,HUGE=font(16,True),font(24,True),font(42,True),font(64,True)
def block(d,x,y,w,h,c):
 d.rectangle((int(x),int(y),int(x+w),int(y+h)),fill=c,outline=(24,29,36),width=2)
 d.line((x+3,y+3,x+w-3,y+3),fill=tuple(min(255,v+20) for v in c),width=2)
def centered(d,x,y,s,f,c):
 d.text((x,y),s,font=f,fill=c,anchor="mm",stroke_width=3,stroke_fill=(12,18,28))
def bg(t,night=False):
 a=np.array([19,29,55] if night else [57,139,211],float); b=np.array([8,13,29] if night else [192,218,239],float)
 v=np.linspace(0,1,H)[:,None,None]; return Image.fromarray(np.repeat((a*(1-v)+b*v).astype("uint8"),W,axis=1))
def world(d,t,fort=False):
 for i in range(9):
  x=i*145-int(t*13)%145; h=65+(i*37%80); block(d,x,300-h,155,h+80,(53+i%3*8,94+i%4*7,70))
 for i in range(16):
  x=i*72-int(t*24)%72; block(d,x,390,74,150,(80,132,64)); block(d,x,390,74,12,(67,168,70))
 if fort:
  block(d,610,190,38,215,(34,37,54)); block(d,790,190,38,215,(34,37,54))
  block(d,630,260,180,145,(29,32,48)); block(d,690,320,60,85,(12,15,24))
  for x in range(590,850,25): block(d,x,402,22,18,(30,130,205))
  for x in range(630,815,36): block(d,x,230,12,12,(80,220,255))
def player(d,x,y,s=1,bandit=False,armor=False,scared=False):
 skin=(219,167,122) if not bandit else (160,111,82); shirt=(68,130,180) if not bandit else (100,42,58)
 if armor: shirt=(75,105,157)
 block(d,x-17*s,y+48*s,14*s,22*s,(37,42,57)); block(d,x+3*s,y+48*s,14*s,22*s,(37,42,57))
 block(d,x-19*s,y+13*s,40*s,39*s,shirt); block(d,x-21*s,y-25*s,44*s,39*s,skin)
 block(d,x-22*s,y-29*s,46*s,12*s,(48,37,31))
 block(d,x-11*s,y-10*s,5*s,6*s,(15,20,28)); block(d,x+7*s,y-10*s,5*s,6*s,(15,20,28))
 if scared: block(d,x-5*s,y+1*s,12*s,5*s,(60,20,25))
def hud(d,money):
 d.rounded_rectangle((18,16,240,60),radius=9,fill=(9,14,25),outline=(242,192,57),width=2)
 d.text((34,25),f"$ {money:,.0f}",font=MD,fill=(255,219,78))
 d.rounded_rectangle((745,16,942,58),radius=9,fill=(9,14,25),outline=(80,210,255),width=2)
 d.text((843,37),"COMMAND SMP",font=SM,fill=(150,230,255),anchor="mm")
def card(im,title,sub):
 lay=Image.new("RGBA",(W,H),(0,0,0,0)); d=ImageDraw.Draw(lay)
 d.rounded_rectangle((35,27,925,113),radius=16,fill=(7,12,25,225),outline=(255,204,65,255),width=3)
 centered(d,480,60,title,BG,(255,218,95)); centered(d,480,94,sub,SM,(240,245,255))
 return Image.alpha_composite(im.convert("RGBA"),lay)
def frame(t):
 act=0 if t<30 else 1 if t<70 else 2 if t<130 else 3
 im=bg(t,act==0 and t%28>17); d=ImageDraw.Draw(im); world(d,t,act>=2)
 money=0 if t<77 else min(1000000,int((t-77)**2*430))
 if act==0:
  block(d,300,320,165,105,(112,76,47)); block(d,288,303,190,25,(90,59,39)); block(d,370,350,28,75,(62,42,31))
  block(d,90,280,20,110,(102,68,38)); block(d,55,240,90,65,(43,117,55)); block(d,500,378,9,25,(49,113,53))
  player(d,155+math.sin(t*.8)*7,350,1.25,scared=t>20)
  if t>10: centered(d,385,260,"HOME SWEET DIRT",MD,(255,239,204))
  if t>22:
   block(d,720,325,54,70,(49,170,70)); block(d,727,305,40,38,(55,190,78))
   block(d,736,318,6,7,(10,30,15)); block(d,755,318,6,7,(10,30,15)); centered(d,740,270,"!!!",HUGE,(255,75,65))
  hud(d,0)
 elif act==1:
  block(d,280,320,165,105,(105,69,44)); block(d,268,303,190,25,(88,53,35))
  if t<49:
   for i in range(5): player(d,430+i*68,340,.8,True,scared=True)
   for i in range(6):
    x=260+i*58; block(d,x,405,25,22,(185,52,43)); d.text((x+12,416),"TNT",font=font(9,True),fill="white",anchor="mm")
   player(d,155,350,1.2,scared=True); centered(d,480,245,"RAID INCOMING",BG,(255,91,75))
  else:
   block(d,0,400,960,140,(37,151,205))
   for i in range(5):
    x=90+i*190; d.arc((x,260,x+130,385),0,180,fill=(255,210,80),width=7)
    player(d,x+60,315,.55); centered(d,x+100,250,"Z",(MD),(150,230,255))
   centered(d,480,190,"AFK ZONE",HUGE,(110,255,221)); centered(d,480,250,"REST. EARN. BUILD.",MD,(255,255,255))
  hud(d,0)
 elif act==2:
  stage=t-70; block(d,65,300,360,125,(30,35,52)); player(d,240,350,1.5,armor=stage>30)
  for i in range(8):
   x=480+i*43; y=385-int(min(1,stage/60)*i*19); block(d,x,y,32,38,(230,177,42))
  centered(d,660,195,f"$ {money:,.0f}",BG,(255,222,83))
  h=int(40+min(1,stage/55)*190); block(d,700,410-h,190,h,(35,38,55))
  if stage>22:
   for x in range(620,910,35): block(d,x,405,28,13,(35,155,219))
  if stage>42:
   for i in range(7): block(d,660+i*34,260,12,12,(70,225,255))
  centered(d,480,130,"BUILD THE EMPIRE",BG,(255,219,90)); hud(d,money)
 else:
  player(d,490,335,1.8,armor=True)
  for i in range(4):
   x=120+i*105; player(d,x,350,.9,True,scared=True)
   centered(d,x,255,"!" if t<151 else "X",MD,(255,115,80))
  if 139<t<160:
   for x in (150,350,650,820): d.ellipse((x-28,390,x+35,425),fill=(100,230,110),outline=(25,80,40),width=3)
  centered(d,480,130,"NOT THIS TIME.",BG,(255,224,95)); hud(d,1000000)
 for i in range(22):
  x=(i*137+int(t*30))%W; y=(i*71+int(math.sin(t+i)*18))%H
  if i%3==0: d.ellipse((x,y,x+3,y+3),fill=(255,225,130))
 if t<2: im=card(im,"COMMAND SMP","FROM DIRT SHACK TO UNRAIDABLE EMPIRE")
 if 29<t<32: im=card(im,"THE RAID","EVERYTHING CAN BE TAKEN")
 if 69<t<72: im=card(im,"THE TURNING POINT","AFK. EARN. EXPAND.")
 if 129<t<132: im=card(im,"THEY CAME BACK","THEY SHOULD NOT HAVE")
 if t>169:
  im=bg(t).convert("RGBA"); q=ImageDraw.Draw(im); q.rounded_rectangle((105,100,855,440),radius=28,fill=(8,15,30,235),outline=(255,205,70,255),width=5)
  centered(q,480,205,"CommandSMP",HUGE,(255,215,75)); centered(q,480,285,"BUILD YOUR EMPIRE.",BG,(225,240,255))
  centered(q,480,355,"commandsmp.mcsh.gg",MD,(110,225,255)); centered(q,480,405,"JOIN THE STORY",SM,(255,255,255))
 q=ImageDraw.Draw(im); q.rectangle((0,0,W,12),fill=(4,7,14)); q.rectangle((0,H-12,W,H),fill=(4,7,14))
 return np.asarray(im.convert("RGB"))
def soundtrack(path):
 rate=22050; total=rate*DURATION; s=np.zeros(total,dtype=np.float32); beat=60/112; scale=[0,3,5,7,10,12,10,7]
 for n in range(int(DURATION/beat)):
  a=int(n*beat*rate); b=min(total,a+int(.24*rate)); tt=np.arange(b-a)/rate
  root=[110,98,130.8,146.8][(n//4)%4]; s[a:b]+=.13*np.sin(2*np.pi*root*tt)*np.exp(-tt*5)+.055*np.sin(2*np.pi*root*2*2**(scale[n%8]/12)*tt)*np.exp(-tt*8)
  if n%2==0: s[a:b]+=.025*np.random.default_rng(n).normal(size=b-a)*np.exp(-tt*18)
 for sec,freq in [(2,440),(28,90),(46,65),(70,520),(95,660),(130,180),(150,740),(171,880),(178,1200)]:
  a=int(sec*rate); n=min(int(.55*rate),total-a); tt=np.arange(n)/rate; s[a:a+n]+=.2*np.sin(2*np.pi*freq*tt)*np.exp(-tt*5)
 s=np.tanh(s*1.6)*.78
 with wave.open(path,"wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate); w.writeframes((s*32767).astype("<i2").tobytes())
def main():
 silent=OUT+"/silent.mp4"; writer=imageio.get_writer(silent,fps=FPS,codec="libx264",quality=8,macro_block_size=1,ffmpeg_params=["-pix_fmt","yuv420p","-movflags","+faststart"])
 for i in range(FPS*DURATION):
  writer.append_data(frame(i/FPS))
  if i%(FPS*10)==0: print(f"Rendered {i/FPS:.0f}/{DURATION}s",flush=True)
 writer.close(); audio=OUT+"/music.wav"; soundtrack(audio)
 final=OUT+"/CommandSMP_Trailer.mp4"
 subprocess.run(["ffmpeg","-y","-i",silent,"-i",audio,"-c:v","copy","-c:a","aac","-b:a","160k","-shortest","-movflags","+faststart",final],check=True)
 os.remove(silent); os.remove(audio); print("Finished:",final)
if __name__=="__main__": main()
