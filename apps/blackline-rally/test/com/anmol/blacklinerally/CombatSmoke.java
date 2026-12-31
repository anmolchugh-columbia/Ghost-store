package com.anmol.blacklinerally;
import com.anmol.blacklinerally.RallyServer.Car;
import com.anmol.blacklinerally.RallyServer.Room;
public final class CombatSmoke {
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
 static Room room(){Room r=new Room();r.code="TEST";r.host="host";Car a=new Car();a.id="a";a.name="Driver";a.color="#34d8ff";Car b=new Car();b.id="b";b.name="Rival";b.color="#ff7950";r.players.add(a);r.players.add(b);r.cars.addAll(r.players);RacingRules.reset(r);r.phase="race";r.start=System.currentTimeMillis();b.s=25;return r;}
 static void steps(Room r,int n){for(int i=0;i<n;i++)RacingRules.step(r,.05,System.currentTimeMillis());}
 public static void main(String[] args){
  RacingRules.curvature=new double[256];
  Room r=room();Car a=r.cars.get(0),b=r.cars.get(1);a.inventory[0]="spark";check(RacingRules.use(r,a,0),"spark use");check(a.inventory[0]==null,"consumed slot");steps(r,10);check(b.health==66&&a.hits==1,"guided projectile damage");
  r=room();a=r.cars.get(0);b=r.cars.get(1);b.inventory[0]="ward";RacingRules.use(r,b,0);RacingRules.hit(r,a,b,34);check(b.health==100&&b.shield==0,"shield blocks one hit");
  r=room();a=r.cars.get(0);b=r.cars.get(1);b.s=15;a.inventory[0]="pulse";RacingRules.use(r,a,0);check(b.health==76,"pulse radius damage");a.health=45;a.inventory[1]="repair";RacingRules.use(r,a,1);check(a.health==95,"repair restores hull");check(!RacingRules.use(r,a,-1),"invalid slot rejected");
  r=room();a=r.cars.get(0);b=r.cars.get(1);b.s=200;a.s=37;a.l=0;a.v=40;steps(r,1);check(a.inventory[0]!=null,"track pickup collected");
  r=room();a=r.cars.get(0);b=r.cars.get(1);b.s=500;a.v=32;a.steer=1;steps(r,1);double lateral=a.lateral;a.steer=0;steps(r,1);check(lateral>0&&a.lateral>0&&a.lateral<lateral,"steering inertia and grip");
  a.steer=.2;a.drift=1;a.v=32;steps(r,16);check(a.driftCharge>.28,"drift charge");a.drift=0;steps(r,1);check(a.turbo>0,"drift release turbo");
  r=room();a=r.cars.get(0);b=r.cars.get(1);b.health=20;RacingRules.hit(r,a,b,34);check(b.wreck>0&&a.wrecks==1,"temporary wreck");steps(r,40);check(b.health==100&&b.wreck==0&&b.invulnerable>0,"wreck recovery");
  b.shield=4;r.phase="paused";double t=r.raceTime;steps(r,10);check(r.raceTime==t&&b.shield==4,"combat timers freeze while paused");
  System.out.println("PASS: guided attacks, shields, pulse, repair, pickup collection, inertia, drift turbo, wreck recovery, pause timers");
 }
}
