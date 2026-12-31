package com.anmol.blacklinerally;

import android.content.res.AssetManager;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;

/** Local-network HTTP/SSE host and authoritative simulation. No cloud service or Node runtime. */
public final class RallyServer implements Closeable {
    private final AssetManager assets;
    private final Map<String,Room> rooms = new LinkedHashMap<>();
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final ExecutorService clients = new ThreadPoolExecutor(0,32,20,TimeUnit.SECONDS,new SynchronousQueue<Runnable>());
    private final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor();
    private final SecureRandom random = new SecureRandom();
    private ServerSocket listener;
    private volatile boolean running;
    private long last = System.nanoTime();
    private static final double LENGTH=971.1370473792324, WIDTH=17;
    private static final String[] COLORS={"#34d8ff","#ff7950","#c698ff","#d8f15a","#aab7c7","#fc527d"};
    static final class Car {
        String id,name,color; boolean ai,finished,boost,connected=true; int streams;
        double s,l,v,energy=55,steer,gas,brake,drift,inputBoost;
        long lastInput=System.currentTimeMillis(),finishTime;
    }
    static final class Room {
        String code,host,phase="lobby",pausedPhase;
        int laps=3; long start,pausedAt,touched=System.currentTimeMillis();
        List<Car> players=new ArrayList<>(),cars=new ArrayList<>();
    }
    public RallyServer(AssetManager assets) {this.assets=assets;}
    public void start() throws IOException {
        try {listener=new ServerSocket(8080,32,InetAddress.getByName("0.0.0.0"));}
        catch (BindException used) {listener=new ServerSocket(0,32,InetAddress.getByName("0.0.0.0"));}
        running=true;
        Thread accept=new Thread(() -> {
            while(running) try {
                Socket socket=listener.accept(); socket.setSoTimeout(5000); socket.setTcpNoDelay(true);
                sockets.add(socket);
                try {clients.execute(() -> handle(socket));}
                catch (RejectedExecutionException full) {sockets.remove(socket); socket.close();}
            } catch(IOException ignored) {}
        },"rally-http"); accept.setDaemon(true); accept.start();
        clock.scheduleAtFixedRate(() -> {try {synchronized(this){long n=System.nanoTime();double dt=clamp((n-last)/1e9,0,.05);last=n;long now=System.currentTimeMillis();for(Room r:rooms.values())step(r,dt,now);Iterator<Room> it=rooms.values().iterator();while(it.hasNext()){Room r=it.next();if(now-r.touched>21600000)it.remove();}}} catch(Exception ignored){}},0,16,TimeUnit.MILLISECONDS);
    }
    public int port(){return listener.getLocalPort();}
    private String token(int bytes) {byte[] b=new byte[bytes];random.nextBytes(b);StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
    private static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
    private static double mod(double v,double m){return ((v%m)+m)%m;}
    private static JSONObject obj(Object... pairs) throws JSONException {JSONObject j=new JSONObject();for(int i=0;i<pairs.length;i+=2)j.put((String)pairs[i],pairs[i+1]);return j;}
    private static void clear(Car p){p.steer=p.gas=p.brake=p.drift=p.inputBoost=0;p.boost=false;}
    private Car add(Room r,String name) {Car p=new Car();p.id=token(18);name=name.trim();p.name=name.isEmpty()?"Racer":name.substring(0,Math.min(name.length(),20));p.color=COLORS[r.players.size()];r.players.add(p);r.cars=new ArrayList<>(r.players);return p;}
    private static Car player(Room r,String id){for(Car p:r.players)if(p.id.equals(id))return p;return null;}
    private void reset(Room r){r.pausedAt=0;r.pausedPhase=null;int i=0;for(Car p:r.cars){p.s=-i*6;p.l=i%2==1?3:-3;p.v=0;p.energy=55;p.finished=false;p.finishTime=0;clear(p);i++;}r.phase="countdown";r.start=System.currentTimeMillis()+3000;}
    private void pause(Room r){if(r.phase.equals("race")||r.phase.equals("countdown")){r.pausedPhase=r.phase;r.pausedAt=System.currentTimeMillis();r.phase="paused";for(Car p:r.cars)clear(p);}}
    public synchronized void pauseAll(){for(Room r:rooms.values())pause(r);}
    private void step(Room r,double dt,long now){
        if(r.phase.equals("countdown")&&now>=r.start)r.phase="race";
        if(!r.phase.equals("race"))return;
        for(Car p:r.cars){
            if(p.finished){p.v=0;continue;}
            double steer=p.steer,gas=p.gas,brake=p.brake,drift=p.drift,boost=p.inputBoost;
            if(p.ai){double goal=Math.sin(p.s/34+p.id.charAt(0))*3;steer=clamp((goal-p.l)*.55,-1,1);gas=1;brake=drift=0;boost=p.energy>85?1:0;}
            else if(now-p.lastInput>650){steer=gas=brake=drift=boost=0;}
            double off=Math.max(0,Math.abs(p.l)-WIDTH*.47);p.boost=boost>0&&p.energy>0&&p.v>5;
            double max=(p.ai?37:44)+(p.boost?15:0)-Math.min(off*4,26);
            p.v=clamp(p.v+(gas*17-brake*30-(gas>0?1.7:7)-off*1.3+(p.boost?17:0))*dt,0,Math.max(8,max));
            p.l=clamp(p.l+steer*(p.v*.30+1.2)*(drift>0?1.7:1)*dt,-WIDTH*.85,WIDTH*.85);
            p.s+=p.v*dt*(drift>0?.96:1);
            p.energy=clamp(p.energy+(p.boost?-34:7+(drift>0&&p.v>12?14:0))*dt,0,100);
            if(p.s>=r.laps*LENGTH){p.finished=true;p.finishTime=now-r.start;p.v=0;p.boost=false;}
        }
        for(int i=0;i<r.cars.size();i++)for(int j=i+1;j<r.cars.size();j++){
            Car a=r.cars.get(i),b=r.cars.get(j);if(a.finished||b.finished)continue;
            double ds=mod(a.s-b.s+LENGTH/2,LENGTH)-LENGTH/2,dl=a.l-b.l;
            if(Math.abs(ds)<4.5&&Math.abs(dl)<2.2){double push=(2.2-Math.abs(dl))*.28,sign=dl==0?(i%2==1?1:-1):Math.signum(dl);a.l=clamp(a.l+push*sign,-WIDTH*.85,WIDTH*.85);b.l=clamp(b.l-push*sign,-WIDTH*.85,WIDTH*.85);(ds<0?a:b).v*=.975;}
        }
        boolean done=true;for(Car p:r.players)if(!p.finished)done=false;if(done)r.phase="results";
    }
    private JSONObject snapshot(Room r) throws JSONException {
        JSONArray players=new JSONArray(),cars=new JSONArray(),finish=new JSONArray();
        for(Car p:r.players)players.put(obj("id",p.id,"name",p.name,"color",p.color,"connected",p.connected));
        List<Car> sorted=new ArrayList<>(r.cars);Collections.sort(sorted,(a,b) -> a.finished&&b.finished?Long.compare(a.finishTime,b.finishTime):a.finished?-1:b.finished?1:Double.compare(b.s,a.s));
        int place=1;for(Car p:sorted){cars.put(obj("id",p.id,"name",p.name,"color",p.color,"ai",p.ai,"connected",p.connected,"s",p.s,"l",p.l,"v",p.v,"energy",p.energy,"boost",p.boost,"finished",p.finished,"finishTime",p.finished?p.finishTime:JSONObject.NULL,"place",place++));if(p.finished)finish.put(p.name);}
        long now=System.currentTimeMillis();
        return obj("code",r.code,"phase",r.phase,"pausedPhase",r.pausedPhase==null?JSONObject.NULL:r.pausedPhase,"start",r.start,"now",now,"laps",r.laps,"length",LENGTH,"players",players,"cars",cars,"finishOrder",finish,"elapsed",r.phase.equals("lobby")?0:Math.max(0,((r.phase.equals("paused")?r.pausedAt:now)-r.start)/1000.0));
    }
    private static JSONArray addresses() throws SocketException {
        JSONArray a=new JSONArray();Enumeration<NetworkInterface> ns=NetworkInterface.getNetworkInterfaces();
        while(ns.hasMoreElements()){NetworkInterface n=ns.nextElement();if(!n.isUp()||n.isLoopback())continue;Enumeration<InetAddress> ips=n.getInetAddresses();while(ips.hasMoreElements()){InetAddress ip=ips.nextElement();if(ip instanceof Inet4Address&&!ip.isLoopbackAddress())a.put(ip.getHostAddress());}}
        return a;
    }
    private static final class Reply {int status;JSONObject body;Reply(int s,JSONObject b){status=s;body=b;}}
    private static Reply ok() throws JSONException{return new Reply(200,obj("ok",true));}
    private static Reply error(int s,String e) throws JSONException{return new Reply(s,obj("error",e));}
    private synchronized Reply api(String path,JSONObject b) throws Exception {
        if(path.equals("/api/info"))return new Reply(200,obj("addresses",addresses(),"port",port()));
        if(path.equals("/api/room")){if(rooms.size()>=32)return error(503,"Too many rooms");Room r=new Room();do{r.code=token(3).toUpperCase(Locale.ROOT);}while(rooms.containsKey(r.code));r.host=token(18);rooms.put(r.code,r);return new Reply(201,obj("code",r.code,"host",r.host));}
        Room r=rooms.get(b.optString("room").toUpperCase(Locale.ROOT));if(r==null)return error(404,"Room not found. Check the code.");r.touched=System.currentTimeMillis();
        Car p=player(r,b.optString("id"));
        switch(path){
            case "/api/join":
                if(!r.phase.equals("lobby"))return error(409,"Race in progress. Wait for the lobby.");if(r.players.size()>=4)return error(409,"Room is full (4 racers).");
                p=add(r,b.optString("name","Racer"));return new Reply(201,obj("id",p.id,"name",p.name,"color",p.color));
            case "/api/input":
                if(p==null)return error(403,"Unknown racer");
                p.steer=number(b,"steer",-1);p.gas=number(b,"gas",0);p.brake=number(b,"brake",0);p.drift=number(b,"drift",0);p.inputBoost=number(b,"boost",0);if(r.phase.equals("paused"))clear(p);p.lastInput=System.currentTimeMillis();p.connected=true;return ok();
            case "/api/leave":
                if(p==null)return error(403,"Unknown racer");p.connected=false;clear(p);if(r.phase.equals("lobby")){r.players.remove(p);r.cars=new ArrayList<>(r.players);}return ok();
        }
        if(!r.host.equals(b.optString("host")))return error(403,"Host only");
        switch(path){
            case "/api/practice":
                if(!r.phase.equals("lobby")||r.players.size()>=4)return error(409,"Unavailable");p=add(r,"Remote");return new Reply(201,obj("id",p.id));
            case "/api/remove":
                if(!r.phase.equals("lobby"))return error(409,"Race in progress");r.players.remove(p);for(int i=0;i<r.players.size();i++)r.players.get(i).color=COLORS[i];r.cars=new ArrayList<>(r.players);return ok();
            case "/api/start":
                if(!(r.phase.equals("lobby")||r.phase.equals("results"))||r.players.isEmpty())return error(409,"Add a racer first");r.laps=(int)clamp(b.optInt("laps",3),1,5);r.cars=new ArrayList<>(r.players);
                String[] names={"Volt","Sable","Kite","Echo"};for(int i=0;i<(int)clamp(b.optInt("ai",0),0,4);i++){Car ai=new Car();ai.id="AI-"+i;ai.ai=true;ai.name=names[i];ai.color=COLORS[(4+i)%COLORS.length];r.cars.add(ai);}reset(r);return ok();
            case "/api/pause":if(!r.phase.equals("countdown")&&!r.phase.equals("race"))return error(409,"No active race to pause");pause(r);return ok();
            case "/api/resume":if(!r.phase.equals("paused"))return error(409,"Race is not paused");r.start+=System.currentTimeMillis()-r.pausedAt;r.phase=r.pausedPhase;r.pausedPhase=null;r.pausedAt=0;for(Car c:r.cars)clear(c);return ok();
            case "/api/lobby":for(Car c:r.cars)clear(c);r.phase="lobby";r.pausedPhase=null;r.pausedAt=0;r.cars=new ArrayList<>(r.players);return ok();
        }
        return error(404,"Unknown operation");
    }
    private static double number(JSONObject b,String k,double lo){double n=b.optDouble(k,0);return Double.isNaN(n)||Double.isInfinite(n)?0:clamp(n,lo,1);}
    private static String line(InputStream in) throws IOException {
        ByteArrayOutputStream b=new ByteArrayOutputStream();int c;while((c=in.read())!=-1){if(c=='\n')break;if(c!='\r')b.write(c);if(b.size()>4096)throw new IOException("Header too large");}return c==-1&&b.size()==0?null:b.toString("UTF-8");
    }
    private static void reply(OutputStream out,int status,String type,byte[] data) throws IOException {
        out.write(("HTTP/1.1 "+status+" "+(status<400?"OK":"Error")+"\r\nContent-Type: "+type+"\r\nContent-Length: "+data.length+"\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.UTF_8));out.write(data);out.flush();
    }
    private void handle(Socket socket){
        try(Socket s=socket){InputStream in=new BufferedInputStream(s.getInputStream());OutputStream out=s.getOutputStream();String first=line(in);if(first==null)return;String[] request=first.split(" ");if(request.length!=3)return;URI uri=URI.create(request[1]);String path=uri.getPath(),method=request[0];int length=0,headers=0;String h;
            while((h=line(in))!=null&&!h.isEmpty()){if(++headers>64)throw new IOException("Too many headers");if(h.toLowerCase(Locale.ROOT).startsWith("content-length:"))length=Integer.parseInt(h.substring(15).trim());}
            if(length<0||length>4096){reply(out,413,"application/json","{\"error\":\"Payload too large\"}".getBytes(StandardCharsets.UTF_8));return;}
            if(path.equals("/api/events")&&method.equals("GET")){stream(uri,s,out);return;}
            if(path.startsWith("/api/")){
                if(!method.equals(path.equals("/api/info")?"GET":"POST")){reply(out,405,"application/json","{\"error\":\"Method not allowed\"}".getBytes(StandardCharsets.UTF_8));return;}
                byte[] data=new byte[length];int offset=0,n;while(offset<length&&(n=in.read(data,offset,length-offset))!=-1)offset+=n;if(offset!=length)return;
                JSONObject b=new JSONObject(length==0?"{}":new String(data,StandardCharsets.UTF_8));Reply r=api(path,b);reply(out,r.status,"application/json",r.body.toString().getBytes(StandardCharsets.UTF_8));return;
            }
            String name=path.equals("/")?"index.html":path.equals("/join")||path.equals("/controller")?"controller.html":path.substring(1);
            if(!name.matches("[a-zA-Z0-9_.-]+")){reply(out,404,"text/plain",new byte[0]);return;}
            try(InputStream asset=assets.open(name)){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] block=new byte[8192];int n;while((n=asset.read(block))!=-1)b.write(block,0,n);String type=name.endsWith(".js")?"application/javascript":name.endsWith(".css")?"text/css":name.endsWith(".html")?"text/html; charset=utf-8":"application/octet-stream";reply(out,200,type,b.toByteArray());}
            catch(FileNotFoundException e){reply(out,404,"text/plain",new byte[0]);}
        }catch(Exception ignored){}finally{sockets.remove(socket);}
    }
    private void stream(URI uri,Socket socket,OutputStream out) throws Exception {
        Map<String,String> query=new HashMap<>();String q=uri.getRawQuery();if(q!=null)for(String part:q.split("&")){String[] pair=part.split("=",2);if(pair.length==2)query.put(URLDecoder.decode(pair[0],"UTF-8"),URLDecoder.decode(pair[1],"UTF-8"));}
        Room r;Car p;
        synchronized(this){r=rooms.get(query.get("room"));if(r==null){reply(out,404,"application/json","{\"error\":\"Room not found\"}".getBytes(StandardCharsets.UTF_8));return;}String key=query.get("key");p=player(r,key);if(!r.host.equals(key)&&p==null){reply(out,403,"application/json","{\"error\":\"Not authorized\"}".getBytes(StandardCharsets.UTF_8));return;}if(p!=null){p.streams++;p.connected=true;}}
        try {
            out.write("HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.UTF_8));
            while(running&&!socket.isClosed()){
                String state;synchronized(this){state=snapshot(r).toString();r.touched=System.currentTimeMillis();}
                out.write(("data: "+state+"\n\n").getBytes(StandardCharsets.UTF_8));out.flush();Thread.sleep(50);
            }
        } finally {synchronized(this){if(p!=null){p.streams=Math.max(0,p.streams-1);if(p.streams==0){p.connected=false;clear(p);}}}}
    }
    @Override public void close(){running=false;clock.shutdownNow();try{listener.close();}catch(Exception ignored){}for(Socket s:sockets)try{s.close();}catch(IOException ignored){}clients.shutdownNow();}
}
