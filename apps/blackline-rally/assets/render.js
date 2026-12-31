import {sample,pose,LENGTH,WIDTH,mod,heightAt} from './track.js';
const rgb=h=>[parseInt(h.slice(1,3),16)/255,parseInt(h.slice(3,5),16)/255,parseInt(h.slice(5,7),16)/255];
const tint=(a,n)=>a.map(x=>Math.min(1,x*n));const mix=(a,b,t)=>a.map((v,i)=>v+(b[i]-v)*t);
const norm=a=>{const d=Math.hypot(...a)||1;return a.map(x=>x/d)},sub=(a,b)=>a.map((x,i)=>x-b[i]),cross=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],dot=(a,b)=>a.reduce((n,x,i)=>n+x*b[i],0);
function matmul(a,b){const o=new Float32Array(16);for(let c=0;c<4;c++)for(let r=0;r<4;r++)for(let k=0;k<4;k++)o[c*4+r]+=a[k*4+r]*b[c*4+k];return o;}
function perspective(fov,a,n,f){const t=1/Math.tan(fov/2);return new Float32Array([t/a,0,0,0,0,t,0,0,0,0,(f+n)/(n-f),-1,0,0,2*f*n/(n-f),0]);}
function look(eye,target){const z=norm(sub(eye,target)),x=norm(cross([0,1,0],z)),y=cross(z,x);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,-dot(x,eye),-dot(y,eye),-dot(z,eye),1]);}
function model(x,y,z,a=0,k=1){const c=Math.cos(a)*k,s=Math.sin(a)*k;return new Float32Array([c,0,-s,0,0,k,0,0,s,0,c,0,x,y,z,1]);}
const id=model(0,0,0);class Geo{constructor(){this.data=[]}tri(a,b,c,col){const n=norm(cross(sub(c,a),sub(b,a)));for(const p of [a,b,c])this.data.push(...p,...col,...n)}quad(a,b,c,d,col){this.tri(a,b,c,col);this.tri(a,c,d,col)}box(x,y,z,w,h,l,col){const a=[x-w/2,y,z-l/2],b=[x+w/2,y,z-l/2],c=[x+w/2,y,z+l/2],d=[x-w/2,y,z+l/2],e=[a[0],y+h,a[2]],f=[b[0],y+h,b[2]],g=[c[0],y+h,c[2]],i=[d[0],y+h,d[2]];this.quad(e,f,g,i,col);this.quad(a,b,f,e,tint(col,.72));this.quad(d,c,g,i,tint(col,.85));this.quad(a,d,i,e,tint(col,.65));this.quad(b,c,g,f,tint(col,.92));}}
function point(s,l,y){const p=pose(s,l);return [p.x,y+heightAt(s),p.z];}
function strip(g,s,t,a,b,y,col){g.quad(point(s,a,y),point(s,b,y),point(t,b,y),point(t,a,y),col);}
function makeWorld(){const g=new Geo();g.quad([-550,-.25,-550],[550,-.25,-550],[550,-.25,550],[-550,-.25,550],rgb('#142431'));const N=Math.ceil(LENGTH/2.5),step=LENGTH/N;for(let i=0;i<N;i++){let s=i*step,t=(i+1)*step;strip(g,s,t,-12,12,-.02,rgb('#253440'));strip(g,s,t,-8.5,8.5,.01,rgb(i%3===0?'#263949':'#243545'));for(const side of [-1,1]){strip(g,s,t,side*8.2,side*8.5,.035,rgb('#e0e9ee'));strip(g,s,t,side*8.5,side*9.3,.07,rgb(i%4<2?'#ffad57':'#1f5971'));strip(g,s,t,side*10.5,side*10.68,.07,rgb('#39d1ef'));if(i%12===0){let p=pose(s,side*11);g.box(p.x,heightAt(s),p.z,.35,5,.35,rgb('#2c5363'));g.box(p.x,heightAt(s)+4.9,p.z,.65,.18,.65,rgb('#94f3ff'));}}if(i%6<2)strip(g,s,t,-.09,.09,.035,rgb('#aeb7b6'));}
for(let i=0;i<12;i++){let s=0;strip(g,s,s+1.2,-8.2+i*1.37,-8.2+(i+1)*1.37,.05,rgb(i%2?'#f6f9fa':'#11191e'));strip(g,s+1.2,s+2.4,-8.2+i*1.37,-8.2+(i+1)*1.37,.05,rgb(i%2?'#11191e':'#f6f9fa'));}
let seed=777;const rnd=()=>((seed=Math.imul(seed,1664525)+1013904223>>>0)/4294967296);const track=Array.from({length:200},(_,i)=>sample(i*LENGTH/200));for(let i=0;i<220;i++){let x=(rnd()-.5)*680,z=(rnd()-.5)*680;let d=Math.min(...track.map(p=>Math.hypot(p.x-x,p.z-z)));if(d<22)continue;let w=7+rnd()*22,l=7+rnd()*22,h=7+rnd()*55;let col=mix(rgb('#1d3445'),rgb('#385067'),rnd());g.box(x,0,z,w,h,l,col);for(let j=4;j<h-3;j+=5){if(rnd()<.7){const light=rnd()<.7?rgb('#356d86'):rgb('#e5a865');g.box(x,j,z+l/2+.025,w*.7,.22,.04,light);g.box(x+w/2+.025,j,z,.04,.22,l*.7,light);}}if(rnd()<.24)g.box(x,h,z,w*.76,.3,l*.76,rgb('#399aa3'));}
// Elevated waterfront barriers, reflective paint, and illuminated race gantries.
for(let s=0;s<LENGTH;s+=5){for(const side of [-1,1]){const a=side*9.6,b=side*10;g.quad(point(s,a,.1),point(s+5,a,.1),point(s+5,a,.85),point(s,a,.85),rgb('#254354'));strip(g,s,s+3,side*7.7,side*7.88,.045,rgb('#316f89'));if(Math.floor(s/5)%4===0)strip(g,s,s+2,side*9.7,side*9.9,.9,rgb('#70d8ea'));}if(s%30===0){const q=pose(s,0);g.box(q.x,0,q.z,5,heightAt(s),3,rgb('#20343e'));}}
for(const s of [0,LENGTH*.33,LENGTH*.66]){for(const side of [-1,1]){const q=pose(s,side*11);g.box(q.x,heightAt(s),q.z,1,8,1,rgb('#294b60'));}g.quad(point(s,-12,7),point(s,12,7),point(s,12,8),point(s,-12,8),rgb('#224556'));g.quad(point(s+.05,-11,7.25),point(s+.05,11,7.25),point(s+.05,11,7.6),point(s+.05,-11,7.6),rgb('#58e7f5'));}
return g;}
function makeCar(color){
 const g=new Geo(),paint=rgb(color),dark=rgb('#101721'),glass=rgb('#264758');
 g.box(0,.28,0,2.12,.35,4.5,tint(paint,.6));g.box(0,.57,-.08,2.02,.28,4.15,paint);
 // Tapered nose, swept windscreen, coupe roof, rear diffuser and spoiler.
 g.quad([-1,.63,2.23],[1,.63,2.23],[.95,.92,.82],[-.95,.92,.82],tint(paint,1.08));
 g.quad([-.82,.93,.82],[.82,.93,.82],[.68,1.43,.12],[-.68,1.43,.12],glass);
 g.quad([-.68,1.43,.12],[.68,1.43,.12],[.66,1.4,-.82],[-.66,1.4,-.82],tint(paint,1.15));
 g.quad([-.66,1.4,-.82],[.66,1.4,-.82],[.84,.91,-1.45],[-.84,.91,-1.45],glass);
 for(const side of [-1,1]){g.quad([side*.9,.91,.66],[side*.68,1.4,.1],[side*.66,1.37,-.8],[side*.87,.91,-1.38],glass);g.box(side*.77,1.08,-1.95,.1,.33,.1,dark);g.box(side*.7,.63,2.24,.48,.14,.055,rgb('#c8f5ff'));g.box(side*.67,.63,-2.28,.61,.1,.06,rgb('#ff355b'));g.box(side*.94,.34,0,.08,.1,3.9,tint(paint,1.3));
 for(const z of [-1.38,1.38]){const x=side*1.04,y=.37,r=.37;for(let i=0;i<12;i++){const a=i*Math.PI/6,b=(i+1)*Math.PI/6;const A=[x-.17,y+Math.sin(a)*r,z+Math.cos(a)*r],B=[x+.17,A[1],A[2]],C=[x+.17,y+Math.sin(b)*r,z+Math.cos(b)*r],D=[x-.17,C[1],C[2]];g.quad(A,B,C,D,dark);g.tri([x+side*.18,y,z],[x+side*.18,y+Math.sin(a)*r*.68,z+Math.cos(a)*r*.68],[x+side*.18,y+Math.sin(b)*r*.68,z+Math.cos(b)*r*.68],rgb(i%3?'#728594':'#182330'));}}}
 g.box(0,1.35,-1.95,2.12,.1,.4,dark);g.box(0,.29,-2.22,1.6,.12,.18,dark);g.box(0,.835,1.45,.19,.025,1.25,rgb('#e3f2f8'));return g;
}
function ring(color,r=1){const g=new Geo();for(let i=0;i<32;i++){const a=i*Math.PI/16,b=(i+1)*Math.PI/16;g.quad([Math.sin(a)*r,0,Math.cos(a)*r],[Math.sin(b)*r,0,Math.cos(b)*r],[Math.sin(b)*(r+.075),0,Math.cos(b)*(r+.075)],[Math.sin(a)*(r+.075),0,Math.cos(a)*(r+.075)],rgb(color));}return g;}
function gem(color){const g=new Geo(),c=rgb(color);for(let i=0;i<4;i++){const a=i*Math.PI/2,b=(i+1)*Math.PI/2;const p=[Math.sin(a)*.65,0,Math.cos(a)*.65],q=[Math.sin(b)*.65,0,Math.cos(b)*.65];g.tri([0,.95,0],p,q,tint(c,.75+i*.1));g.tri([0,-.55,0],q,p,tint(c,.6));}return g;}
export class Renderer {
 constructor(canvas){
  this.canvas=canvas;const gl=canvas.getContext('webgl',{antialias:true,alpha:false});if(!gl)throw Error('WebGL is unavailable. Enable hardware acceleration.');this.gl=gl;
  const compile=(type,src)=>{const s=gl.createShader(type);gl.shaderSource(s,src);gl.compileShader(s);if(!gl.getShaderParameter(s,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(s));return s;};
  const program=gl.createProgram();
  gl.attachShader(program,compile(gl.VERTEX_SHADER,`attribute vec3 pos,color,nrm;uniform mat4 mvp,world;varying vec3 v,n,wp;varying float depth;void main(){gl_Position=mvp*vec4(pos,1.);v=color;n=mat3(world)*nrm;wp=(world*vec4(pos,1.)).xyz;depth=gl_Position.w;}`));
  gl.attachShader(program,compile(gl.FRAGMENT_SHADER,`precision mediump float;varying vec3 v,n,wp;varying float depth;uniform vec3 eye;uniform float glow;void main(){vec3 N=normalize(n);vec3 L=normalize(vec3(-.4,.9,.3));float diffuse=max(0.,dot(N,L));vec3 H=normalize(L+normalize(eye-wp));float spec=pow(max(0.,dot(N,H)),32.);vec3 lit=v*(.48+diffuse*.62)+vec3(.42,.68,.85)*spec*.32;lit=mix(lit,v*1.18,glow);float fog=smoothstep(85.,330.,depth);gl_FragColor=vec4(mix(lit,vec3(.035,.065,.12),fog),1.);}`));
  gl.linkProgram(program);if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw Error(gl.getProgramInfoLog(program));gl.useProgram(program);
  this.pos=gl.getAttribLocation(program,'pos');this.color=gl.getAttribLocation(program,'color');this.normal=gl.getAttribLocation(program,'nrm');for(const key of ['mvp','world','eye','glow'])this[key]=gl.getUniformLocation(program,key);
  gl.enable(gl.DEPTH_TEST);gl.enable(gl.SCISSOR_TEST);this.scene=this.buffer(makeWorld());this.cars=new Map();this.smooth=new Map();this.rings=new Map();this.gems=new Map();
  this.pickupColors={spark:'#ffb75d',ward:'#6adfff',pulse:'#cf86ff',repair:'#72ffab'};
  for(const [type,color]of Object.entries(this.pickupColors)){this.gems.set(type,this.buffer(gem(color)));this.rings.set(color,this.buffer(ring(color)));}
  for(const color of ['#ffe590','#ff9b55','#ffb36b','#55e9ff'])this.rings.set(color,this.buffer(ring(color)));
  const trail=new Geo();trail.box(0,.35,-3,.5,.22,2,rgb('#66eaff'));this.trail=this.buffer(trail);
  const shadow=new Geo();shadow.quad([-1.32,0,-2.6],[1.32,0,-2.6],[1.32,0,2.6],[-1.32,0,2.6],rgb('#09111c'));this.shadow=this.buffer(shadow);
 }
 buffer(g){const gl=this.gl,b=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,b);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(g.data),gl.STATIC_DRAW);return {b,n:g.data.length/9};}
 draw(mesh,m,world=id,glow=0){const gl=this.gl;gl.bindBuffer(gl.ARRAY_BUFFER,mesh.b);for(const [at,offset]of [[this.pos,0],[this.color,12],[this.normal,24]]){gl.vertexAttribPointer(at,3,gl.FLOAT,false,36,offset);gl.enableVertexAttribArray(at);}gl.uniformMatrix4fv(this.mvp,false,m);gl.uniformMatrix4fv(this.world,false,world);gl.uniform1f(this.glow,glow);gl.drawArrays(gl.TRIANGLES,0,mesh.n);}
 render(state,time,preview=false){
  const gl=this.gl,c=this.canvas,dt=Math.min(.05,(time-(this.lastTime??time-16))/1000),blend=1-Math.exp(-14*dt);this.lastTime=time;
  const scale=Math.min(devicePixelRatio||1,1.35),w=Math.max(1,Math.round(c.clientWidth*scale)),h=Math.max(1,Math.round(c.clientHeight*scale));if(c.width!==w||c.height!==h){c.width=w;c.height=h;}
  const cars=state?.cars||[],players=state?.players||[],active=new Set(cars.map(p=>p.id));for(const key of this.smooth.keys())if(!active.has(key))this.smooth.delete(key);
  for(const p of cars){let sm=this.smooth.get(p.id);if(!sm||Math.abs(sm.s-p.s)>24)sm={s:p.s,l:p.l,yaw:p.yaw||0,fov:67};sm.s+=(p.s-sm.s)*blend;sm.l+=(p.l-sm.l)*blend;sm.yaw+=((p.yaw||0)-sm.yaw)*blend;sm.fov+=((64+Math.min(8,(p.v||0)*.14)+(p.boost?5:0))-sm.fov)*blend;this.smooth.set(p.id,sm);}
  const views=preview?[{s:(time*.012)%LENGTH,l:0}]:players.map(p=>cars.find(c=>c.id===p.id)||p).filter(p=>Number.isFinite(p.s));
  const n=Math.max(1,views.length),cols=n>1?2:1,rows=n>2?2:1;gl.scissor(0,0,w,h);gl.clearColor(.018,.028,.05,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
  for(let i=0;i<n;i++){
   const p=views[i]||{s:0,l:0},sm=this.smooth.get(p.id)||p,x=Math.floor(i%cols*w/cols),y=h-Math.floor((Math.floor(i/cols)+1)*h/rows),vw=Math.floor(w/cols),vh=Math.floor(h/rows);gl.viewport(x,y,vw,vh);gl.scissor(x,y,vw,vh);gl.clearColor(.035,.065,.12,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
   const behind=pose(sm.s-10.5,sm.l*.78),ahead=pose(sm.s+18,sm.l*.35),eye=[behind.x,behind.y+(preview?6.5:4.8),behind.z],target=[ahead.x,ahead.y+1.15,ahead.z],vp=matmul(perspective((sm.fov||67)*Math.PI/180,vw/vh,.35,400),look(eye,target));gl.uniform3fv(this.eye,eye);this.draw(this.scene,vp);
   const drawAt=(mesh,s,l,y,a=0,k=1,glow=0)=>{const q=pose(s,l),world=model(q.x,q.y+y,q.z,a,k);this.draw(mesh,matmul(vp,world),world,glow);};
   for(const pickup of state?.pickups||[]){if(!pickup.ready||Math.abs(mod(pickup.s-sm.s+LENGTH/2,LENGTH)-LENGTH/2)>150)continue;const color=this.pickupColors[pickup.type];drawAt(this.gems.get(pickup.type),pickup.s,pickup.l,1.25+Math.sin(time*.003+pickup.s)*.18,time*.0015,1,1);drawAt(this.rings.get(color),pickup.s,pickup.l,.08,0,1.25,1);}
   for(const car of cars){
    const cs=this.smooth.get(car.id)||car,q=pose(cs.s,cs.l),angle=Math.atan2(q.tx,q.tz)+(cs.yaw||0);if(!this.cars.has(car.color)){this.cars.set(car.color,this.buffer(makeCar(car.color)));this.rings.set(car.color,this.buffer(ring(car.color)));}
    drawAt(this.shadow,cs.s,cs.l,.06,Math.atan2(q.tx,q.tz));
    if(!(car.wreck>0&&Math.floor(time/90)%2))drawAt(this.cars.get(car.color),cs.s,cs.l,.12,angle);
    if(car.boost||car.turbo>0)drawAt(this.trail,cs.s,cs.l,.15,angle,.8+Math.sin(time*.05)*.15,1);
    if(car.drifting){drawAt(this.rings.get(car.color),cs.s-1,cs.l,.09,0,1.4,1);}
    if(car.shield>0){drawAt(this.rings.get(this.pickupColors.ward),cs.s,cs.l,.65+Math.sin(time*.005)*.2,0,2.9,1);drawAt(this.rings.get(this.pickupColors.ward),cs.s,cs.l,.1,0,2.5,1);}
   }
   for(const bolt of state?.bolts||[]){const q=pose(bolt.s,bolt.l);drawAt(this.gems.get('spark'),bolt.s,bolt.l,.8,time*.008,.48,1);drawAt(this.trail,bolt.s,bolt.l,.2,Math.atan2(q.tx,q.tz),.6,1);}
   for(const effect of state?.effects||[]){const color=this.rings.has(effect.color)?effect.color:'#ffe590',k=effect.kind==='pulse'?1+effect.age*24:1+effect.age*5;drawAt(this.rings.get(color),effect.s,effect.l,.15+effect.age*.3,0,k,1);if(effect.kind==='impact')for(let j=0;j<5;j++)drawAt(this.gems.get('spark'),effect.s+Math.cos(j*2.4)*effect.age*6,effect.l+Math.sin(j*2.4)*effect.age*5,.7+Math.sin(effect.age*3)*2,j,.15,1);}
  }
 }
}
