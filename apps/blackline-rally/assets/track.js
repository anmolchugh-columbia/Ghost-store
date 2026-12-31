// Original track: a continuous waterfront circuit. Units are meters.
const control=[[-100,-80],[-42,-111],[29,-94],[102,-102],[145,-30],[103,34],[130,96],[62,142],[-14,103],[-95,138],[-156,62],[-145,-17]];
function curve(i,t){const n=control.length,p=control[(i+n-1)%n],a=control[i%n],b=control[(i+1)%n],c=control[(i+2)%n];return [0,1].map(k=>.5*((2*a[k])+(-p[k]+b[k])*t+(2*p[k]-5*a[k]+4*b[k]-c[k])*t*t+(-p[k]+3*a[k]-3*b[k]+c[k])*t*t*t));}
const raw=[];let total=0;for(let i=0;i<control.length;i++)for(let j=0;j<80;j++){const p=curve(i,j/80),last=raw[raw.length-1];if(last)total+=Math.hypot(p[0]-last.x,p[1]-last.z);raw.push({x:p[0],z:p[1],s:total});}total+=Math.hypot(raw[0].x-raw[raw.length-1].x,raw[0].z-raw[raw.length-1].z);raw.push({...raw[0],s:total});
export const LENGTH=total, WIDTH=17;export const mod=(v,m)=>((v%m)+m)%m;
export function sample(s){s=mod(s,LENGTH);let lo=0,hi=raw.length-1;while(hi-lo>1){const m=(lo+hi)>>1;if(raw[m].s<=s)lo=m;else hi=m;}const a=raw[lo],b=raw[hi],f=(s-a.s)/(b.s-a.s),dx=b.x-a.x,dz=b.z-a.z,n=Math.hypot(dx,dz);return {x:a.x+dx*f,z:a.z+dz*f,tx:dx/n,tz:dz/n,nx:-dz/n,nz:dx/n};}
export function pose(s,l=0){const p=sample(s);return {...p,x:p.x+p.nx*l,z:p.z+p.nz*l,y:heightAt(s)};}
export const COLORS=['#34d8ff','#ff7950','#c698ff','#d8f15a','#aab7c7','#fc527d'];

export const heightAt=s=>6+3*Math.sin(s/LENGTH*Math.PI*2)+1.5*Math.sin(s/LENGTH*Math.PI*4);
