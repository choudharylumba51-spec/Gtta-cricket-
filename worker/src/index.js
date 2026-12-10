
import { DurableObject } from "cloudflare:workers";

export class RoomState extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.ctx.storage.sql.exec("CREATE TABLE IF NOT EXISTS room_state (id INTEGER PRIMARY KEY CHECK (id = 1), data TEXT NOT NULL)");
    this.ctx.storage.sql.exec("CREATE TABLE IF NOT EXISTS voice_signals (id INTEGER PRIMARY KEY AUTOINCREMENT, data TEXT NOT NULL)");
  }
  readRoom() {
    const rows = this.ctx.storage.sql.exec("SELECT data FROM room_state WHERE id = 1").toArray();
    return rows.length ? JSON.parse(rows[0].data) : null;
  }
  writeRoom(room) {
    this.ctx.storage.sql.exec("INSERT INTO room_state (id, data) VALUES (1, ?) ON CONFLICT(id) DO UPDATE SET data = excluded.data", JSON.stringify(room));
  }
  ensureRoom(room) {
    const current = this.readRoom();
    if (current) return current;
    this.writeRoom(room);
    return room;
  }
  getRoom() { return this.readRoom(); }
  act(playerId, request) {
    const room = this.readRoom();
    if (!room || room.expiresAt <= Date.now()) return { status: 404, error: "Room not found or expired" };
    if (playerId !== room.hostId && playerId !== room.guestId) return { status: 403, error: "Not a room player" };
    const action = String(request?.action || "");
    if (action === "ready") {
      room.ready = room.ready || {};
      room.ready[playerId] = true;
      room.updatedAt = new Date().toISOString();
      this.writeRoom(room);
      return { room };
    }
    if (action === "start") {
      if (playerId !== room.hostId) return { status: 403, error: "Only room host can start" };
      if (!room.ready?.[room.hostId] || !room.ready?.[room.guestId]) return { status: 409, error: "Dono players pehle READY karein" };
      const format = String(request?.format || "match-1-over");
      if (!["match-1-over", "match-3-over", "match-5-over", "match-test"].includes(format)) return { status: 400, error: "Invalid match format" };
      room.status = "started";
      room.startedAt = new Date().toISOString();
      room.updatedAt = room.startedAt;
      room.match = { status: "playing", format, innings: 1, battingPlayerId: room.hostId, bowlingPlayerId: room.guestId, runs: 0, wickets: 0, balls: 0, firstInningsRuns: 0, firstInningsWickets: 0, target: 0, pending: {}, lastEvent: "Match shuru! Host batting, guest bowling.", events: [] };
      this.writeRoom(room);
      return { room };
    }
    if (action !== "ball") return { status: 400, error: "Invalid room action" };
    const m = room.match;
    if (!m || m.status !== "playing") return { status: 409, error: "Match is not playing" };
    if (playerId !== m.battingPlayerId && playerId !== m.bowlingPlayerId) return { status: 403, error: "Not a match player" };
    const role = playerId === m.battingPlayerId ? "bat" : "bowl";
    const choice = String(request?.choice || "").toUpperCase();
    const valid = role === "bat" ? ["DEFEND", "DRIVE", "PULL", "CUT"] : ["PACE", "SWING", "YORKER", "BOUNCER"];
    if (!valid.includes(choice)) return { status: 400, error: "Invalid play choice" };
    m.pending = m.pending || {};
    if (m.pending[playerId]) return { status: 409, error: "Aapki choice is ball ke liye already submit hai" };
    m.pending[playerId] = { role, choice, at: Date.now() };
    if (m.pending[room.hostId] && m.pending[room.guestId]) {
      const bat = m.pending[m.battingPlayerId].choice;
      const bowl = m.pending[m.bowlingPlayerId].choice;
      const roll = Math.random();
      let outcome;
      if ((bat === "DEFEND" && bowl === "YORKER" && roll < .12) || (bat === "PULL" && bowl === "BOUNCER" && roll < .18) || (bat === "CUT" && bowl === "SWING" && roll < .14)) outcome = -1;
      else {
        const base = bat === "DRIVE" ? [0, 1, 2, 4, 6] : bat === "PULL" ? [0, 1, 2, 3, 4, 6] : bat === "CUT" ? [0, 1, 2, 4] : [0, 0, 1, 1, 2];
        outcome = base[Math.floor(Math.random() * base.length)];
        if (bowl === "YORKER" && outcome > 2) outcome = 1;
        if (bowl === "BOUNCER" && outcome === 6) outcome = 2;
      }
      m.balls++;
      if (outcome < 0) m.wickets++; else m.runs += outcome;
      const ev = { ball: m.balls, innings: m.innings, batChoice: bat, bowlChoice: bowl, outcome, runs: m.runs, wickets: m.wickets, at: new Date().toISOString() };
      m.events = (m.events || []).concat([ev]).slice(-30);
      m.lastEvent = outcome < 0 ? "WICKET! " + bat + " vs " + bowl : outcome + " run(s) · " + bat + " vs " + bowl;
      m.pending = {};
      const maxBalls = m.format === "match-1-over" ? 6 : m.format === "match-3-over" ? 18 : m.format === "match-5-over" ? 30 : 120;
      if (m.wickets >= 10 || m.balls >= maxBalls || (m.innings === 2 && m.target > 0 && m.runs >= m.target)) {
        if (m.innings === 1) {
          m.firstInningsRuns = m.runs; m.firstInningsWickets = m.wickets; m.target = m.runs + 1;
          m.innings = 2; m.battingPlayerId = room.guestId; m.bowlingPlayerId = room.hostId;
          m.runs = 0; m.wickets = 0; m.balls = 0; m.lastEvent = "Innings change! Guest batting. Target " + m.target;
        } else {
          m.status = "completed"; m.result = m.runs >= m.target ? "Guest won" : m.runs === m.firstInningsRuns ? "Tie" : "Host won";
          m.lastEvent = "MATCH OVER · " + m.result; room.status = "completed";
        }
      }
    }
    room.match = m;
    room.updatedAt = new Date().toISOString();
    this.writeRoom(room);
    return { room };
  }
  async fetch(request) {
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") return new Response("WebSocket upgrade required", { status: 426 });
    const room = this.readRoom();
    const playerId = new URL(request.url).searchParams.get("playerId");
    if (!room || ![room.hostId, room.guestId].includes(playerId)) return new Response("Not a room member", { status: 403 });
    const pair = new WebSocketPair();
    const client = pair[0], server = pair[1];
    if (this.ctx.getWebSockets().length === 0) this.ctx.storage.sql.exec("DELETE FROM voice_signals");
    this.ctx.acceptWebSocket(server, [playerId]);
    const queued = this.ctx.storage.sql.exec("SELECT data FROM voice_signals ORDER BY id").toArray();
    for (const row of queued) { try { server.send(row.data); } catch {} }
    return new Response(null, { status: 101, webSocket: client });
  }
  websocketMessage(socket, message) {
    if (typeof message !== "string" || message.length > 65536) return;
    let payload;
    try { payload = JSON.parse(message); } catch { return; }
    if (!["offer", "answer", "ice", "hangup"].includes(payload?.type)) return;
    const text = JSON.stringify(payload);
    this.ctx.storage.sql.exec("INSERT INTO voice_signals (data) VALUES (?)", text);
    for (const peer of this.ctx.getWebSockets()) if (peer !== socket) { try { peer.send(text); } catch {} }
    if (payload.type === "answer") this.ctx.storage.sql.exec("DELETE FROM voice_signals");
  }
}

const json=(d,s=200)=>new Response(JSON.stringify(d),{status:s,headers:{"content-type":"application/json; charset=utf-8","cache-control":"no-store"}});
const cors={"access-control-allow-origin":"*","access-control-allow-methods":"GET,POST,PUT,DELETE,OPTIONS","access-control-allow-headers":"content-type,x-player-key,x-player-id"};
const reply=(d,s=200)=>{const r=json(d,s),h=new Headers(r.headers);for(const[k,v]of Object.entries(cors))h.set(k,v);return new Response(r.body,{status:s,headers:h});};
const chars=[["kanvraj","Kanvraj"],["hitesh","Hitesh"],["ramesh","Ramesh"],["junja","Junja"],["jeetu","Jeetu"],["manish","Manish"]].map(([id,name])=>({id,name}));
const loginHashes={kanvraj:"87d3591e9f901d41a6bbda812aab31786f3c92559b855288c4986168afc2f92e",hitesh:"e6cc6fe483004d4c367e854f4b9ca7f3c97e5c3c79d66867c19f253f8ab1ec70",ramesh:"cb58b6cf24b98439c0db0b92cb407109c4ae803db6dcf940c46073b77a54c863",junja:"deb27a0fa84b75160b05c8f7a23d8b1a03b20e236cb199ab34df109f38696d26",jeetu:"1af3b41d9dfa2fa784c6617c9cbb1b62805a57b243e076aca0add2b4573102d6",manish:"86bab5aed8daab8ba4788e9ec6bc9df443999b91f258ec6f59890c4f4c82b086"};
const formats=["batting-1-over","batting-5-over","test","bowling-1-over","bowling-2-over","bowling-3-over","match-1-over","match-3-over","match-5-over","match-test"],uid=()=>crypto.randomUUID(),clean=v=>String(v||"Player").trim().replace(/[<>]/g,"").slice(0,24)||"Player";
async function hash(v){let d=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(v));return[...new Uint8Array(d)].map(x=>x.toString(16).padStart(2,"0")).join("")}
async function body(r){try{return await r.json()}catch{return null}}
async function auth(r,e){let id=r.headers.get("x-player-id")||"",key=r.headers.get("x-player-key")||"",a=await e.GATTA_CRICKET_DATA.get("auth:"+id,"json");return id&&key.length>=24&&a?.accountId&&a?.keyHash===await hash(key)?id:null}
function periods(date){let p=Object.fromEntries(new Intl.DateTimeFormat("en-CA",{timeZone:"Asia/Kolkata",year:"numeric",month:"2-digit",day:"2-digit"}).formatToParts(new Date(date)).map(x=>[x.type,x.value])),day=p.year+"-"+p.month+"-"+p.day,u=new Date(day+"T00:00:00Z"),mon=new Date(u.getTime()-((u.getUTCDay()+6)%7)*86400000).toISOString().slice(0,10);return{daily:day,weekly:mon,monthly:day.slice(0,7),total:"all"}}
export default{async fetch(req,e){if(req.method==="OPTIONS")return new Response(null,{status:204,headers:cors});let u=new URL(req.url),p=u.pathname;try{
if(p==="/"||p==="/api/health")return reply({app:"Gatta Cricket",status:"online",apiVersion:3,storage:"Cloudflare KV",payments:false,firebase:false});
if(p==="/api/config")return reply({name:"Gatta Cricket",version:3,characters:chars,matchFormats:formats});
if(p==="/api/auth/guest"&&req.method==="POST")return reply({error:"Open registration is disabled. Use your assigned Login ID and Login Code."},403);
if(p==="/api/auth/login"&&req.method==="POST"){let b=await body(req),accountId=String(b?.loginId||"").trim().toLowerCase(),code=String(b?.loginCode||"").trim().toUpperCase(),c=chars.find(x=>x.id===accountId);if(!c||code.length<12)return reply({error:"Invalid Login ID or Login Code"},401);let savedHash=await e.GATTA_CRICKET_DATA.get("login-code:"+accountId),expected=savedHash||loginHashes[accountId];if(!expected||await hash(code)!==expected)return reply({error:"Invalid Login ID or Login Code"},401);let playerId="gatta-"+accountId,playerKey=[...crypto.getRandomValues(new Uint8Array(32))].map(x=>x.toString(16).padStart(2,"0")).join(""),now=new Date().toISOString(),profile=await e.GATTA_CRICKET_DATA.get("player:"+playerId,"json");if(!profile)profile={playerId,name:c.name,details:"",createdAt:now,updatedAt:now,selectedCharacter:null,saveCharacter:false,matches:0,runs:0,wickets:0,bestScore:0};profile.name=c.name;profile.updatedAt=now;await e.GATTA_CRICKET_DATA.put("auth:"+playerId,JSON.stringify({accountId,keyHash:await hash(playerKey)}));await e.GATTA_CRICKET_DATA.put("player:"+playerId,JSON.stringify(profile));return reply({playerId,playerKey,profile,mustChangeCode:!savedHash},200)}
if(p==="/api/leaderboard"&&req.method==="GET"){let period=u.searchParams.get("period")||"total";if(!["daily","weekly","monthly","total"].includes(period))return reply({error:"Invalid period"},400);let k=periods(u.searchParams.get("date")||new Date().toISOString()),all=await e.GATTA_CRICKET_DATA.get("leaderboard:"+period+":"+k[period],"json")||[],rows=chars.map(c=>{let a=all.filter(x=>x.characterId===c.id);return{characterId:c.id,characterName:c.name,runs:a.reduce((s,x)=>s+(x.runs||0),0),wickets:a.reduce((s,x)=>s+(x.wickets||0),0),matches:a.reduce((s,x)=>s+(x.matches||0),0),bestScore:Math.max(0,...a.map(x=>x.bestScore||0))}}).sort((a,b)=>b.runs-a.runs||b.wickets-a.wickets||b.matches-a.matches);return reply({period,players:rows.map((x,i)=>({...x,rank:i+1}))})}
let pid=await auth(req,e);if(!pid)return reply({error:"Unauthorized"},401);let profile=await e.GATTA_CRICKET_DATA.get("player:"+pid,"json");if(!profile)return reply({error:"Profile missing"},404);if(p==="/api/room/voice"&&req.method==="GET"&&req.headers.get("Upgrade")?.toLowerCase()==="websocket"){let roomId=await e.GATTA_CRICKET_DATA.get("player-room:"+pid),room=roomId?await e.GATTA_CRICKET_DATA.get("room:"+roomId,"json"):null;if(!room||room.expiresAt<=Date.now()||![room.hostId,room.guestId].includes(pid))return reply({error:"Voice room not found"},404);let stub=e.ROOMS.getByName(roomId);await stub.ensureRoom(room);let target=new URL("https://roomstate/voice");target.searchParams.set("playerId",pid);return stub.fetch(new Request(target.toString(),req))}

if(p==="/api/player/login-code"&&req.method==="PUT"){let b=await body(req),newCode=String(b?.newLoginCode||"").trim().toUpperCase(),a=await e.GATTA_CRICKET_DATA.get("auth:"+pid,"json");if(newCode.length<12||newCode.length>64||!/^[A-Z0-9]+$/.test(newCode))return reply({error:"Login Code must be 12-64 letters or numbers"},400);if(!a?.accountId)return reply({error:"Account is not enabled for Login Code"},403);await e.GATTA_CRICKET_DATA.put("login-code:"+a.accountId,await hash(newCode));return reply({success:true})}
if(p==="/api/friends"&&req.method==="GET"){let friends=[],incoming=[],outgoing=[];for(const c of chars){let other="gatta-"+c.id;if(other===pid)continue;let fr=await e.GATTA_CRICKET_DATA.get("friend:"+pid+":"+other,"json");if(fr)friends.push({playerId:other,name:c.name,createdAt:fr.createdAt});let ik="friendreq:"+other+":"+pid,ok="friendreq:"+pid+":"+other,ir=await e.GATTA_CRICKET_DATA.get(ik,"json"),or=await e.GATTA_CRICKET_DATA.get(ok,"json"),now=Date.now();if(ir){if(ir.expiresAt<=now)await e.GATTA_CRICKET_DATA.delete(ik);else incoming.push({playerId:other,name:c.name,createdAt:ir.createdAt,expiresAt:ir.expiresAt})}if(or){if(or.expiresAt<=now)await e.GATTA_CRICKET_DATA.delete(ok);else outgoing.push({playerId:other,name:c.name,createdAt:or.createdAt,expiresAt:or.expiresAt})}}return reply({playerId:pid,friends,incoming,outgoing})}
if(p==="/api/friends/requests"&&req.method==="POST"){let b=await body(req),target=String(b?.targetPlayerId||"").trim().toLowerCase(),c=chars.find(x=>"gatta-"+x.id===target);if(!c)return reply({error:"Invalid Player ID. Only approved players can receive requests."},400);if(target===pid)return reply({error:"You cannot send a request to yourself."},400);if(await e.GATTA_CRICKET_DATA.get("friend:"+pid+":"+target))return reply({error:"Already friends."},409);let key="friendreq:"+pid+":"+target,reverse="friendreq:"+target+":"+pid,existing=await e.GATTA_CRICKET_DATA.get(key,"json"),incoming=await e.GATTA_CRICKET_DATA.get(reverse,"json"),now=Date.now();if(existing&&existing.expiresAt>now)return reply({error:"Friend request already sent."},409);if(incoming&&incoming.expiresAt>now)return reply({error:"This player has already sent you a request. Accept it from Incoming Requests."},409);let reqData={fromId:pid,toId:target,createdAt:new Date(now).toISOString(),expiresAt:now+300000};await e.GATTA_CRICKET_DATA.put(key,JSON.stringify(reqData),{expirationTtl:300});return reply({success:true,request:{playerId:target,name:c.name,expiresAt:reqData.expiresAt}},201)}
if(p.startsWith("/api/friends/requests/")&&req.method==="PUT"&&p.endsWith("/accept")){let from=p.split("/")[4],c=chars.find(x=>"gatta-"+x.id===from);if(!c||from===pid)return reply({error:"Invalid request."},400);let key="friendreq:"+from+":"+pid,rq=await e.GATTA_CRICKET_DATA.get(key,"json");if(!rq)return reply({error:"Request expired or no longer available."},410);if(rq.expiresAt<=Date.now()){await e.GATTA_CRICKET_DATA.delete(key);return reply({error:"Request expired after 5 minutes."},410)}let createdAt=new Date().toISOString(),a={playerId:from,name:c.name,createdAt},b={playerId:pid,name:profile.name,createdAt};await e.GATTA_CRICKET_DATA.put("friend:"+pid+":"+from,JSON.stringify(a));await e.GATTA_CRICKET_DATA.put("friend:"+from+":"+pid,JSON.stringify(b));await e.GATTA_CRICKET_DATA.delete(key);let roomId="room-"+uid().slice(0,8),room={roomId,hostId:from,hostName:c.name,guestId:pid,guestName:profile.name,status:"waiting",createdAt,expiresAt:Date.now()+1800000,mode:"match",format:"match-1-over"};await e.GATTA_CRICKET_DATA.put("room:"+roomId,JSON.stringify(room),{expirationTtl:1800});await e.GATTA_CRICKET_DATA.put("player-room:"+from,roomId,{expirationTtl:1800});await e.GATTA_CRICKET_DATA.put("player-room:"+pid,roomId,{expirationTtl:1800});await e.ROOMS.getByName(roomId).ensureRoom(room);return reply({success:true,friend:a,room})}
if(p.startsWith("/api/friends/requests/")&&req.method==="DELETE"){let from=p.split("/")[4],c=chars.find(x=>"gatta-"+x.id===from);if(!c||from===pid)return reply({error:"Invalid request."},400);let key="friendreq:"+from+":"+pid,rq=await e.GATTA_CRICKET_DATA.get(key,"json");if(!rq)return reply({error:"Request expired or no longer available."},410);await e.GATTA_CRICKET_DATA.delete(key);return reply({success:true})}
if(p==="/api/room"&&req.method==="GET"){let roomId=await e.GATTA_CRICKET_DATA.get("player-room:"+pid);if(!roomId)return reply({room:null});let room=await e.GATTA_CRICKET_DATA.get("room:"+roomId,"json");if(!room||room.expiresAt<=Date.now()){await e.GATTA_CRICKET_DATA.delete("player-room:"+pid);return reply({room:null})}let stub=e.ROOMS.getByName(roomId),state=await stub.getRoom()||await stub.ensureRoom(room);return reply({room:state})}
if(p==="/api/room"&&req.method==="PUT"){let roomId=await e.GATTA_CRICKET_DATA.get("player-room:"+pid),room=roomId?await e.GATTA_CRICKET_DATA.get("room:"+roomId,"json"):null;if(!room||room.expiresAt<=Date.now())return reply({error:"Room not found or expired"},404);let b=await body(req),stub=e.ROOMS.getByName(roomId);await stub.ensureRoom(room);let result=await stub.act(pid,b);if(result.error)return reply({error:result.error},result.status||400);room=result.room;await e.GATTA_CRICKET_DATA.put("room:"+roomId,JSON.stringify(room),{expirationTtl:Math.max(60,Math.ceil((room.expiresAt-Date.now())/1000))});return reply({room})}
if(p==="/api/player/profile"&&req.method==="GET")return reply({profile});
if(p==="/api/player/character"&&req.method==="PUT"){let b=await body(req);if(!b||!chars.some(c=>c.id===b.characterId))return reply({error:"Select a valid character"},400);if(!b.saveForever)return reply({selectedCharacter:profile.selectedCharacter,saveCharacter:profile.saveCharacter,sessionOnly:true});profile.selectedCharacter=b.characterId;profile.saveCharacter=true;profile.updatedAt=new Date().toISOString();await e.GATTA_CRICKET_DATA.put("player:"+pid,JSON.stringify(profile));return reply({selectedCharacter:profile.selectedCharacter,saveCharacter:profile.saveCharacter,sessionOnly:false})}
if(p==="/api/player/profile"&&req.method==="PUT"){let b=await body(req);if(!b||typeof b.name!=="string")return reply({error:"Name required"},400);profile.name=clean(b.name);profile.details=String(b.details||"").trim().slice(0,500);if(b.selectedCharacter!==undefined){if(b.selectedCharacter!==null&&!chars.some(c=>c.id===b.selectedCharacter))return reply({error:"Invalid character"},400);profile.selectedCharacter=b.selectedCharacter}if(b.saveCharacter!==undefined)profile.saveCharacter=Boolean(b.saveCharacter);profile.updatedAt=new Date().toISOString();await e.GATTA_CRICKET_DATA.put("player:"+pid,JSON.stringify(profile));return reply({profile})}
if(p==="/api/matches"&&req.method==="GET")return reply({matches:(await e.GATTA_CRICKET_DATA.get("matches:"+pid,"json")||[]).slice(0,200)});
if(p==="/api/matches"&&req.method==="POST"){let b=await body(req),r=Number(b?.runs),balls=Number(b?.balls),w=Number(b?.wickets),c=chars.find(x=>x.id===b?.characterId);if(!c)return reply({error:"Select character"},400);if(![r,balls,w].every(Number.isInteger)||r<0||r>500||balls<1||balls>300||w<0||w>10)return reply({error:"Invalid score"},400);let now=new Date().toISOString(),format=formats.includes(b.format)?b.format:"match-1-over",mode=["batting","bowling","match"].includes(b.mode)?b.mode:"match",m={matchId:uid(),playerId:pid,characterId:c.id,characterName:c.name,mode,format,runs:r,balls,wickets:w,result:String(b.result||"completed").slice(0,24),createdAt:now},history=await e.GATTA_CRICKET_DATA.get("matches:"+pid,"json")||[];history.unshift(m);await e.GATTA_CRICKET_DATA.put("matches:"+pid,JSON.stringify(history.slice(0,200)));profile.matches=(profile.matches||0)+1;profile.runs=(profile.runs||0)+r;profile.wickets=(profile.wickets||0)+w;profile.bestScore=Math.max(profile.bestScore||0,r);profile.updatedAt=now;await e.GATTA_CRICKET_DATA.put("player:"+pid,JSON.stringify(profile));let ks=periods(now);for(let period of ["daily","weekly","monthly","total"]){let key="leaderboard:"+period+":"+ks[period],a=await e.GATTA_CRICKET_DATA.get(key,"json")||[],old=a.find(x=>x.playerId===pid&&x.characterId===c.id),entry={playerId:pid,characterId:c.id,runs:(old?.runs||0)+r,wickets:(old?.wickets||0)+w,matches:(old?.matches||0)+1,bestScore:Math.max(old?.bestScore||0,r)},next=a.filter(x=>!(x.playerId===pid&&x.characterId===c.id));next.push(entry);await e.GATTA_CRICKET_DATA.put(key,JSON.stringify(next.slice(0,1000)))}return reply({match:m,profile})}
if(p==="/api/player/stats"&&req.method==="GET"){let history=await e.GATTA_CRICKET_DATA.get("matches:"+pid,"json")||[],played=[...new Set(history.map(x=>x.format))];return reply({stats:{matches:profile.matches||0,runs:profile.runs||0,wickets:profile.wickets||0,bestScore:profile.bestScore||0,average:profile.matches?Number((profile.runs/profile.matches).toFixed(2)):0},playedFormats:played,notPlayedFormats:formats.filter(x=>!played.includes(x)),recentMatches:history.slice(0,200)})}
return reply({error:"Route not found"},404)
}catch(err){return reply({error:"Internal server error",detail:String(err?.message||err)},500)}}};