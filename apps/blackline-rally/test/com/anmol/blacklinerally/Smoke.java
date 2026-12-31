package com.anmol.blacklinerally;
import android.content.res.AssetManager;
import java.net.*;
import java.net.http.*;
import java.io.*;
import org.json.*;
public class Smoke {
 static final HttpClient client=HttpClient.newHttpClient();static String base;
 static JSONObject post(String action, JSONObject body,int expected)throws Exception {
  HttpResponse<String> res=client.send(HttpRequest.newBuilder(URI.create(base+"/api/"+action)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(),HttpResponse.BodyHandlers.ofString());
  if(res.statusCode()!=expected)throw new AssertionError(action+": "+res.statusCode()+" "+res.body());return new JSONObject(res.body());
 }
 static JSONObject next(BufferedReader in)throws Exception{String line;while((line=in.readLine())!=null)if(line.startsWith("data: "))return new JSONObject(line.substring(6));throw new AssertionError("SSE closed");}
 public static void main(String[] args)throws Exception{
  try(RallyServer server=new RallyServer(new AssetManager())){
   server.start();base="http://127.0.0.1:"+server.port();
   if(client.send(HttpRequest.newBuilder(URI.create(base+"/")).build(),HttpResponse.BodyHandlers.ofString()).statusCode()!=200)throw new AssertionError("Assets missing");
   JSONObject owner=post("room",new JSONObject(),201),auth=new JSONObject().put("room",owner.getString("code")).put("host",owner.getString("host"));
   for(int i=0;i<4;i++)post("join",new JSONObject().put("room",owner.getString("code")).put("name","Driver "+i),201);
   post("join",new JSONObject().put("room",owner.getString("code")),409);
   post("start",new JSONObject().put("room",owner.getString("code")).put("host","wrong"),403);
   post("start",auth.put("ai",2).put("laps",1),200);
   HttpResponse<InputStream> events=client.send(HttpRequest.newBuilder(URI.create(base+"/api/events?room="+owner.getString("code")+"&key="+owner.getString("host"))).build(),HttpResponse.BodyHandlers.ofInputStream());
   try(BufferedReader in=new BufferedReader(new InputStreamReader(events.body()))){
    JSONObject s=next(in);if(s.getJSONArray("cars").length()!=6)throw new AssertionError("Missing racers");
    post("pause",auth,200);do{s=next(in);}while(!s.getString("phase").equals("paused"));
    double distance=s.getJSONArray("cars").getJSONObject(0).getDouble("s"),elapsed=s.getDouble("elapsed");
    for(int i=0;i<3;i++)s=next(in);
    if(s.getDouble("elapsed")!=elapsed||s.getJSONArray("cars").getJSONObject(0).getDouble("s")!=distance)throw new AssertionError("Pause changed state");
    post("resume",auth,200);do{s=next(in);}while(!s.getString("phase").equals("race"));
    String id=s.getJSONArray("players").getJSONObject(0).getString("id");
    JSONObject input=new JSONObject().put("room",owner.getString("code")).put("id",id).put("gas",1);
    for(int i=0;i<6;i++){post("input",input,200);s=next(in);}
    boolean moving=false;for(int i=0;i<s.getJSONArray("cars").length();i++){JSONObject c=s.getJSONArray("cars").getJSONObject(i);if(c.getString("id").equals(id)&&c.getDouble("v")>0)moving=true;}
    if(!moving)throw new AssertionError("Phone input did not accelerate");
    server.pauseAll();post("resume",auth,200);post("lobby",auth,200);
   }
   System.out.println("PASS: bundled assets, four seats, authority, six racers, SSE, pause/resume, phone acceleration, background pause");
  }
 }
}
