import bpy, math, os
from mathutils import Vector
W,H,FPS,SECONDS=1280,720,12,180
END=FPS*SECONDS
os.makedirs("output",exist_ok=True)
bpy.ops.object.select_all(action="SELECT"); bpy.ops.object.delete(use_global=False)
def material(n,c,metal=0,rough=.8,em=0):
 m=bpy.data.materials.new(n); m.diffuse_color=(*c,1); m.use_nodes=True
 p=m.node_tree.nodes.get("Principled BSDF"); p.inputs["Base Color"].default_value=(*c,1); p.inputs["Metallic"].default_value=metal; p.inputs["Roughness"].default_value=rough
 if em: p.inputs["Emission Color"].default_value=(*c,1); p.inputs["Emission Strength"].default_value=em
 return m
grass=material("Grass",(.12,.3,.12)); dirt=material("Dirt",(.3,.16,.08)); wood=material("Wood",(.3,.13,.05)); leaves=material("Leaves",(.05,.24,.08)); obs=material("Obsidian",(.035,.025,.075),.25,.3); water=material("Water",(.02,.25,.7),.2,.2); gold=material("Gold",(.95,.55,.04),.7,.25); white=material("Pip white",(.96,.97,1)); black=material("Rival black",(.008,.012,.02)); blue=material("Pip blue tunic",(.08,.28,.7)); eye=material("Eyes",(.005,.008,.015)); cyan=material("Shield cyan",(.03,.5,.9),.2,.25,1.5); red=material("TNT red",(.7,.025,.015))
def cube(n,loc,dim,ma,bev=.025):
 bpy.ops.mesh.primitive_cube_add(size=1,location=loc); o=bpy.context.object; o.name=n; o.dimensions=dim; bpy.ops.object.transform_apply(location=False,rotation=False,scale=True); o.data.materials.append(ma)
 if bev: b=o.modifiers.new("Block edge bevel","BEVEL"); b.width=bev; b.segments=1
 return o
def key(o,f,loc): o.location=loc; o.keyframe_insert(data_path="location",frame=f)
def player(name,white_model=True,sc=1):
 root=bpy.data.objects.new(name+" rig",None); bpy.context.collection.objects.link(root)
 base=white if white_model else black; shirt=blue if white_model else black
 def part(label,loc,dim,ma):
  o=cube(name+" "+label,loc,dim,ma); o.parent=root; o.matrix_parent_inverse=root.matrix_world.inverted(); return o
 part("head",(0,0,2.35*sc),(.85*sc,.75*sc,.82*sc),base)
 part("torso",(0,0,1.48*sc),(.78*sc,.45*sc,1.05*sc),shirt)
 part("left eye",(-.18*sc,-.39*sc,2.42*sc),(.09*sc,.035*sc,.09*sc),eye); part("right eye",(.18*sc,-.39*sc,2.42*sc),(.09*sc,.035*sc,.09*sc),eye)
 arms=[]; legs=[]
 for s in (-1,1):
  a=part("arm",(.53*s*sc,0,1.48*sc),(.27*sc,.42*sc,.95*sc),base); arms.append(a)
  l=part("leg",(.2*s*sc,0,.48*sc),(.34*sc,.44*sc,.95*sc),base); legs.append(l)
 for f in range(1,END+1,12):
  ph=math.sin(f*.16)
  for i,o in enumerate(arms+legs):
   o.rotation_euler[0]=ph*.22*(1 if i%2==0 else -1); o.keyframe_insert(data_path="rotation_euler",frame=f)
 return root
# World and cinematic set
cube("Terrain",(0,0,-.7),(85,55,1),grass,0)
for x,y in [(-19,-3),(-14,10),(16,11),(24,-7),(-26,12),(29,14)]:
 cube("Tree trunk",(x,y,2),(1,1,4),wood)
 for z,s in [(4,3),(5.5,2.4),(6.7,1.6)]: cube("Tree crown",(x,y,z),(s,s,s),leaves)
# Starter dirt hut
for x in (-7,-3):
 for y in (-3,1): cube("Dirt shack",(x,y,1.5),(4,.45,3),dirt)
cube("Hut roof",(-5,-1,3.25),(5,5,.45),wood); cube("Door",(-5,-3.3,1),(.8,.12,2),wood)
cube("Wheat patch",(-9,-7,.12),(3,2,.2),dirt)
for i in range(5): cube("Wheat",(-10+i*.45,-7,.5),(.1,.1,.8),gold)
# AFK lagoon and floating beds
cube("AFK lagoon",(5,12,-.1),(18,10,.25),water)
for x in (0,5,10):
 cube("Floatie",(x,12,.3),(2.5,1.1,.25),gold)
# Fortress and moat
for x in (11,25):
 for y in (-8,8): cube("Obsidian tower",(x,y,4),(2.5,2.5,8),obs)
for y in (-8,8): cube("Fortress wall",(18,y,3),(12,.8,6),obs)
for x in (11,25): cube("Fortress side",(x,0,3),(.8,16,6),obs)
cube("Gate",(18,-8.5,2),(3,.2,4),wood); cube("Moat",(18,0,-.05),(19,20,.18),water)
for x in (7,29):
 cube("Trap plate",(x,0,.05),(3,3,.2),red)
 for dx in (-.8,0,.8): cube("Redstone",(x+dx,0,.18),(.12,2.5,.08),gold)
# Cast: Pip is white, every other player is black
pip=player("Pip",True,1.15); raiders=[player("Black raider "+str(i),False,1.05) for i in range(4)]; crew=[player("Black clan player "+str(i),False,.95) for i in range(3)]
for f,p in [(1,(-5,-12,0)),(240,(-5,-6,0)),(420,(-5,-12,0)),(700,(5,12,0)),(1000,(18,-14,0)),(1450,(18,-2,0)),(1800,(18,1,0)),(2160,(18,1,0))]: key(pip,f,p)
for i,r in enumerate(raiders):
 for f,p in [(1,(-18+i*2,-15,0)),(420,(-18+i*2,-15,0)),(570,(17+i,-14,0)),(1450,(17+i,-14,0)),(1600,(29+i*2,-3,0)),(1750,(33+i*2,-13,0)),(2160,(33+i*2,-13,0))]: key(r,f,p)
for i,p in enumerate(crew):
 for f,loc in [(1,(-30,30,0)),(1550,(-30,30,0)),(1900,(12+i*3,17,0)),(2160,(12+i*3,17,0))]: key(p,f,loc)
# TNT props
for i in range(6):
 o=cube("Raid TNT",(-15+i*2,-12,.5),(1,.8,1),red)
 for f,z in [(1,.5),(480,.5),(540,2.5),(600,.5)]: key(o,f,(-15+i*2,-12,z))
# Shield dome with animated visibility
bpy.ops.mesh.primitive_uv_sphere_add(segments=32,ring_count=16,radius=1,location=(18,0,5)); dome=bpy.context.object; dome.name="Fortress shield"; dome.scale=(13,13,10); dome.data.materials.append(cyan); dome.hide_render=True; dome.keyframe_insert(data_path="hide_render",frame=1); dome.keyframe_insert(data_path="hide_render",frame=1150); dome.hide_render=False; dome.keyframe_insert(data_path="hide_render",frame=1250)
# Cinematic camera
bpy.ops.object.camera_add(); cam=bpy.context.object; bpy.context.scene.camera=cam; cam.data.lens=42
def aim(o,t): o.rotation_euler=(Vector(t)-o.location).to_track_quat("-Z","Y").to_euler()
for f,loc,tgt in [(1,(-12,-29,13),(-5,-3,1)),(300,(-9,-27,12),(-5,-2,1)),(420,(-19,-32,18),(-2,-8,1)),(700,(0,-24,19),(5,8,1)),(1000,(8,-29,18),(17,0,2)),(1450,(0,-28,21),(18,0,3)),(1800,(15,-29,16),(18,0,3)),(2050,(18,-30,23),(18,0,3)),(2160,(18,-30,23),(18,0,3))]:
 cam.location=loc; aim(cam,tgt); cam.keyframe_insert(data_path="location",frame=f); cam.keyframe_insert(data_path="rotation_euler",frame=f)
def light(n,loc,power,color,size,target):
 bpy.ops.object.light_add(type="AREA",location=loc); o=bpy.context.object; o.name=n; o.data.energy=power; o.data.color=color; o.data.shape="DISK"; o.data.size=size; aim(o,target)
light("Warm key",(-8,-15,22),2600,(1,.76,.52),14,(0,0,0)); light("Blue rim",(15,10,20),2200,(.3,.6,1),12,(12,0,2)); light("Fill",(0,-4,12),1000,(1,1,1),10,(0,0,0))
scene=bpy.context.scene; scene.world.color=(.12,.16,.23)
# Camera-facing animated titles
def title(body,sub,start,end):
 for label,size,z,col in [(body,.62,.4,(1,.72,.16)),(sub,.25,-.28,(.82,.93,1))]:
  if not label: continue
  cu=bpy.data.curves.new(label,"FONT"); cu.body=label; cu.size=size; cu.align_x="CENTER"; ob=bpy.data.objects.new(label,cu); bpy.context.collection.objects.link(ob); ob.parent=cam; ob.location=(0,z,-7)
  m=material("Glow "+label,col,0,.5,2); ob.data.materials.append(m)
  for f,hidden in [(1,True),(start,True),(start+1,False),(end-1,False),(end,True)]: ob.hide_render=hidden; ob.keyframe_insert(data_path="hide_render",frame=f)
title("COMMAND SMP","FROM DIRT SHACK TO UNRAIDABLE EMPIRE",1,55)
title("THE RAID","EVERYTHING CAN BE TAKEN",360,430)
title("AFK ZONE","REST  /  EARN  /  BUILD",700,770)
title("BUILD THE EMPIRE","UPGRADE. EXPAND. DEFEND.",1000,1080)
title("NOT THIS TIME","THE FORTRESS HOLDS",1600,1680)
title("CommandSMP","commandsmp.mcsh.gg",2050,2161)
scene.frame_start=1; scene.frame_end=END; scene.render.engine="BLENDER_EEVEE_NEXT"; scene.eevee.taa_render_samples=24
scene.render.resolution_x=W; scene.render.resolution_y=H; scene.render.resolution_percentage=100; scene.render.fps=FPS
scene.render.image_settings.file_format="FFMPEG"; scene.render.ffmpeg.format="MPEG4"; scene.render.ffmpeg.codec="H264"; scene.render.ffmpeg.constant_rate_factor="MEDIUM"; scene.render.filepath=os.path.abspath("output/CommandSMP_Trailer.mp4")
scene.view_settings.view_transform="AgX"; scene.frame_set(1)
bpy.ops.render.render(animation=True)
print("3D render complete:",scene.render.filepath)
