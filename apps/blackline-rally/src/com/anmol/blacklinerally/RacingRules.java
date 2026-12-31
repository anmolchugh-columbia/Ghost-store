package com.anmol.blacklinerally;

import android.content.res.AssetManager;
import java.io.*;
import java.util.*;
import org.json.*;
import com.anmol.blacklinerally.RallyServer.Car;
import com.anmol.blacklinerally.RallyServer.Room;

/** Original arcade combat rules. All timers advance with simulation time and freeze on pause. */
final class RacingRules {
    static final double LENGTH=971.1370473792324;
    static final String[] TYPES={"spark","ward","pulse","repair"};
    static double[] curvature;
    static class Pickup {double s,l,cooldown;String type;}
    static class Bolt {double s,l,life=2.6;String owner,target,color;}
    static class Effect {double s,l,age;String kind,color;Effect(double s,double l,String kind,String color){this.s=s;this.l=l;this.kind=kind;this.color=color;}}
    static double clamp(double n,double a,double b){return Math.max(a,Math.min(b,n));}
    static double mod(double n){return ((n%LENGTH)+LENGTH)%LENGTH;}
    static double gap(double a,double b){return mod(a-b+LENGTH/2)-LENGTH/2;}
    static void loadTrack(AssetManager assets)throws Exception {
        try(InputStream in=assets.open("track-physics.json")){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] bytes=new byte[4096];int n;while((n=in.read(bytes))!=-1)b.write(bytes,0,n);JSONArray a=new JSONArray(b.toString("UTF-8"));curvature=new double[a.length()];for(int i=0;i<a.length();i++)curvature[i]=a.getDouble(i);}
    }
    static void reset(Room r){
        r.raceTime=0;r.notice="";r.noticeUntil=0;r.pickups.clear();r.bolts.clear();r.effects.clear();
        for(int i=0;i<12;i++)for(int lane=0;lane<3;lane++){Pickup p=new Pickup();p.s=40+i*LENGTH/12;p.l=(lane-1)*5;p.type=TYPES[(i+lane)%4];r.pickups.add(p);}
        for(Car p:r.cars){p.lateral=p.yaw=p.shield=p.invulnerable=p.wreck=p.hitFlash=p.driftCharge=p.turbo=0;p.aiUse=1.8;p.health=100;p.hits=p.wrecks=0;p.drifting=false;Arrays.fill(p.inventory,null);}
    }
    static void notice(Room r,String text){r.notice=text;r.noticeUntil=r.raceTime+3;}
    static void effect(Room r,double s,double l,String kind,String color){if(r.effects.size()<64)r.effects.add(new Effect(s,l,kind,color));}
    static boolean use(Room r,Car p,int slot){
        if(slot<0||slot>2||p.finished||p.wreck>0||p.inventory[slot]==null)return false;
        String type=p.inventory[slot];p.inventory[slot]=null;
        if(type.equals("ward")){p.shield=5;effect(r,p.s,p.l,"ward","#6adfff");}
        else if(type.equals("repair")){p.health=Math.min(100,p.health+50);effect(r,p.s,p.l,"repair","#72ffab");}
        else if(type.equals("pulse")){
            effect(r,p.s,p.l,"pulse","#cf86ff");
            for(Car other:r.cars)if(other!=p&&!other.finished&&Math.abs(gap(other.s,p.s))<20)hit(r,p,other,24);
        } else {
            Bolt b=new Bolt();b.s=p.s+3;b.l=p.l;b.owner=p.id;b.color=p.color;
            double nearest=120;for(Car other:r.cars)if(other!=p&&!other.finished&&other.wreck<=0){double d=mod(other.s-p.s);if(d>2&&d<nearest){nearest=d;b.target=other.id;}}
            r.bolts.add(b);effect(r,p.s,p.l,"spark",p.color);
        }
        return true;
    }
    static void hit(Room r,Car attacker,Car victim,double damage){
        if(victim.invulnerable>0||victim.wreck>0)return;
        if(victim.shield>0){victim.shield=0;victim.invulnerable=.5;effect(r,victim.s,victim.l,"ward","#6adfff");notice(r,victim.name+" blocked an attack");return;}
        victim.health=Math.max(0,victim.health-damage);victim.v*=.63;victim.hitFlash=.8;victim.invulnerable=.6;
        victim.lateral+=(victim.l>=attacker.l?1:-1)*5;attacker.hits++;
        effect(r,victim.s,victim.l,"impact","#ff9b55");notice(r,attacker.name+" hit "+victim.name);
        if(victim.health<=0){victim.wreck=1.8;victim.v*=.2;attacker.wrecks++;notice(r,attacker.name+" wrecked "+victim.name);}
    }
    static void step(Room r,double dt,long now){
        if(r.phase.equals("countdown")&&now>=r.start)r.phase="race";
        if(!r.phase.equals("race"))return;
        r.raceTime+=dt;
        for(Pickup p:r.pickups)p.cooldown=Math.max(0,p.cooldown-dt);
        Iterator<Effect> ef=r.effects.iterator();while(ef.hasNext()){Effect e=ef.next();e.age+=dt;if(e.age>.85)ef.remove();}
        for(Car p:r.cars){
            if(p.finished){p.v=0;p.boost=p.drifting=false;continue;}
            p.shield=Math.max(0,p.shield-dt);p.invulnerable=Math.max(0,p.invulnerable-dt);p.hitFlash=Math.max(0,p.hitFlash-dt);p.turbo=Math.max(0,p.turbo-dt);
            if(p.wreck>0){p.wreck=Math.max(0,p.wreck-dt);p.boost=p.drifting=false;p.s+=p.v*dt;p.v*=Math.exp(-2*dt);p.lateral=0;if(p.wreck==0){p.health=100;p.invulnerable=2;p.l=clamp(p.l,-7,7);effect(r,p.s,p.l,"repair","#72ffab");}continue;}
            double steer=p.steer,gas=p.gas,brake=p.brake,drift=p.drift,boost=p.inputBoost;
            if(p.ai){
                double goal=Math.sin(p.s/55+p.id.charAt(p.id.length()-1))*4;
                for(Pickup pickup:r.pickups){double d=mod(pickup.s-p.s);if(d<35&&pickup.cooldown==0&&p.inventory[2]==null){goal=pickup.l;break;}}
                steer=clamp((goal-p.l)*.24-p.lateral*.11,-1,1);gas=1;brake=drift=0;boost=p.energy>80?1:0;
                p.aiUse-=dt;if(p.aiUse<=0){for(int slot=0;slot<3;slot++)if(p.inventory[slot]!=null&&(!p.inventory[slot].equals("repair")||p.health<65)){use(r,p,slot);break;}p.aiUse=1.7;}
            } else if(now-p.lastInput>650){steer=gas=brake=drift=boost=0;}
            boolean wasDrifting=p.drifting;p.drifting=drift>0&&p.v>14&&Math.abs(steer)>.15;
            if(p.drifting)p.driftCharge=Math.min(1,p.driftCharge+dt*.55);
            else {if(wasDrifting&&p.driftCharge>.28){p.turbo=.3+p.driftCharge*.85;effect(r,p.s,p.l,"turbo","#55e9ff");}p.driftCharge=Math.max(0,p.driftCharge-dt*2);}
            double off=Math.max(0,Math.abs(p.l)-8),oldS=p.s;
            p.boost=(boost>0&&p.energy>0&&p.v>5)||p.turbo>0;
            double max=(p.ai?44:46)+(p.boost?15:0)-Math.min(off*5,30);
            double drag=1.2+.0022*p.v*p.v+(gas>0?0:5);
            p.v=clamp(p.v+(gas*19-brake*34-drag-off*2+(p.boost?19:0))*dt,0,Math.max(12,max));
            double bend=curvature==null?0:curvature[(int)(mod(p.s)/LENGTH*curvature.length)%curvature.length];
            double grip=p.drifting?1.65:5.2;
            p.lateral+=(steer*(11+p.v*.32)+bend*p.v*p.v*.38-p.lateral*grip)*dt;
            p.lateral=clamp(p.lateral,-15,15);p.l+=p.lateral*dt;
            p.yaw+=(-Math.atan2(p.lateral,Math.max(12,p.v))-(p.drifting?steer*.22:0)-p.yaw)*(1-Math.exp(-8*dt));
            if(Math.abs(p.l)>10.2){p.l=Math.copySign(10.2,p.l);p.lateral*=-.32;p.v*=.92;if(p.hitFlash<=0){p.health=Math.max(1,p.health-4);p.hitFlash=.25;effect(r,p.s,p.l,"impact","#ffb36b");}}
            p.s+=p.v*dt*(p.drifting?.965:1);
            p.energy=clamp(p.energy+(boost>0&&p.boost?-32:6+(p.drifting?18:0))*dt,0,100);
            for(Pickup pickup:r.pickups){if(pickup.cooldown>0||Math.abs(p.l-pickup.l)>2.2)continue;double d=mod(pickup.s-mod(oldS));if(d>p.s-oldS+1.8)continue;for(int slot=0;slot<3;slot++)if(p.inventory[slot]==null){p.inventory[slot]=pickup.type;pickup.cooldown=6;effect(r,pickup.s,pickup.l,"pickup","#ffe590");break;}}
            if(p.s>=r.laps*LENGTH){p.finished=true;p.finishTime=now-r.start;p.v=0;p.boost=p.drifting=false;}
        }
        Iterator<Bolt> bolts=r.bolts.iterator();while(bolts.hasNext()){
            Bolt b=bolts.next();b.life-=dt;Car attacker=null,target=null;for(Car p:r.cars){if(p.id.equals(b.owner))attacker=p;if(p.id.equals(b.target))target=p;}
            if(target!=null&&!target.finished)b.l+=(target.l-b.l)*(1-Math.exp(-3.2*dt));
            double travel=85*dt;boolean used=false;
            for(Car p:r.cars)if(attacker!=null&&p!=attacker&&!p.finished&&p.wreck<=0&&mod(p.s-b.s)<travel+3.5&&Math.abs(p.l-b.l)<2.5){hit(r,attacker,p,34);used=true;break;}
            b.s+=travel;if(used||b.life<=0)bolts.remove();
        }
        for(int i=0;i<r.cars.size();i++)for(int j=i+1;j<r.cars.size();j++){
            Car a=r.cars.get(i),b=r.cars.get(j);if(a.finished||b.finished||a.wreck>0||b.wreck>0)continue;
            double ds=gap(a.s,b.s),dl=a.l-b.l;if(Math.abs(ds)<4.5&&Math.abs(dl)<2.25){double sign=dl==0?(i%2==0?1:-1):Math.signum(dl),push=(2.25-Math.abs(dl))*.35;a.l+=push*sign;b.l-=push*sign;a.lateral+=sign*dt*8;b.lateral-=sign*dt*8;Car rear=ds<0?a:b,front=ds<0?b:a;double speed=rear.v-front.v;rear.v-=Math.max(0,speed)*.18;if(speed>9&&rear.hitFlash==0){effect(r,rear.s,rear.l,"impact","#ffb36b");rear.hitFlash=.2;}}
        }
        boolean done=true;for(Car p:r.players)if(!p.finished)done=false;if(done)r.phase="results";
    }
    static JSONObject enrich(Room r,JSONObject state)throws JSONException {
        JSONArray pickups=new JSONArray(),bolts=new JSONArray(),effects=new JSONArray();
        for(Pickup p:r.pickups)pickups.put(new JSONObject().put("s",p.s).put("l",p.l).put("type",p.type).put("ready",p.cooldown==0));
        for(Bolt b:r.bolts)bolts.put(new JSONObject().put("s",b.s).put("l",b.l).put("color",b.color));
        for(Effect e:r.effects)effects.put(new JSONObject().put("s",e.s).put("l",e.l).put("kind",e.kind).put("color",e.color).put("age",e.age));
        return state.put("pickups",pickups).put("bolts",bolts).put("effects",effects).put("combatTime",r.raceTime).put("notice",r.raceTime<r.noticeUntil?r.notice:"");
    }
}
