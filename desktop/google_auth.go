package main

// Native Google OAuth: system browser, random loopback port, PKCE/S256 and state.
// Only the official read-only YouTube Data API is exposed to the local UI.
import (
 "context"
 "crypto/rand"
 "crypto/sha256"
 "crypto/subtle"
 "encoding/base64"
 "encoding/json"
 "errors"
 "fmt"
 "io"
 "net"
 "net/http"
 "net/url"
 "regexp"
 "strings"
 "sync"
 "time"
)

const youtubeScope = "https://www.googleapis.com/auth/youtube.readonly"
const authPath = "/_witch/google/"
var clientPattern = regexp.MustCompile(`^[A-Za-z0-9_-]+\.apps\.googleusercontent\.com$`)

type googleClient struct {
 ID string `json:"client_id"`
 Secret string `json:"client_secret"`
}
type googleFile struct { Installed *googleClient `json:"installed"` }
func parseGoogleClient(raw []byte) (googleClient,error) {
 var f googleFile
 if len(raw)>32768 || json.Unmarshal(raw,&f)!=nil || f.Installed==nil ||
  !clientPattern.MatchString(f.Installed.ID) || len(f.Installed.ID)>256 ||
  f.Installed.Secret=="" || len(f.Installed.Secret)>256 {
  return googleClient{},errors.New("Elegí el JSON de un cliente OAuth de tipo Aplicación para computadoras.")
 }
 return *f.Installed,nil
}
func randomURLString() (string,error) {
 b:=make([]byte,32); if _,err:=rand.Read(b);err!=nil{return "",err}
 return base64.RawURLEncoding.EncodeToString(b),nil
}
func challengeFor(verifier string) string {
 h:=sha256.Sum256([]byte(verifier));return base64.RawURLEncoding.EncodeToString(h[:])
}
type googleAttempt struct {
 state, verifier, redirect string
 server *http.Server
 used bool
}
type googleAuth struct {
 mu sync.Mutex
 client googleClient
 attempt *googleAttempt
 token string
 expires time.Time
 message string
 open func(string) error
 save func([]byte) error
 http *http.Client
 tokenURL, apiURL string
}
type googleStatus struct {
 Configured bool `json:"configured"`
 Pending bool `json:"pending"`
 Connected bool `json:"connected"`
 Message string `json:"message,omitempty"`
}
func newGoogleAuth(raw []byte,open func(string)error,save func([]byte)error)*googleAuth {
 client,_:=parseGoogleClient(raw)
 return &googleAuth{client:client,open:open,save:save,
  http:&http.Client{Timeout:20*time.Second,CheckRedirect:func(*http.Request,[]*http.Request)error{return http.ErrUseLastResponse}},
  tokenURL:"https://oauth2.googleapis.com/token",apiURL:"https://www.googleapis.com/youtube/v3/"}
}
func (g *googleAuth) status()googleStatus {
 g.mu.Lock();defer g.mu.Unlock()
 if g.token!="" && time.Now().After(g.expires) {g.token="";g.message="La sesión venció. Volvé a iniciar sesión."}
 return googleStatus{Configured:g.client.ID!="",Pending:g.attempt!=nil,Connected:g.token!="",Message:g.message}
}
func (g *googleAuth) cancelLocked(){
 if a:=g.attempt;a!=nil{g.attempt=nil;go a.server.Close()}
 g.token="";g.expires=time.Time{}
}
func (g *googleAuth) cancel(){g.mu.Lock();defer g.mu.Unlock();g.cancelLocked();g.message=""}
func (g *googleAuth) finish(a *googleAttempt,token string,expires int,message string){
 g.mu.Lock()
 if g.attempt!=a{g.mu.Unlock();return}
 g.attempt=nil;g.message=message
 if token!=""{g.token=token;g.expires=time.Now().Add(time.Duration(expires)*time.Second)}
 g.mu.Unlock()
 // Let the browser receive the completion page before shutting down loopback.
 go func(){ctx,cancel:=context.WithTimeout(context.Background(),3*time.Second);defer cancel();a.server.Shutdown(ctx)}()
}
func (g *googleAuth) start()error{
 g.mu.Lock()
 if g.client.ID==""{g.mu.Unlock();return errors.New("Configurá primero el cliente de Google.")}
 g.cancelLocked();g.message=""
 c:=g.client
 state,err:=randomURLString();if err!=nil{g.mu.Unlock();return err}
 verifier,err:=randomURLString();if err!=nil{g.mu.Unlock();return err}
 listener,err:=net.Listen("tcp4","127.0.0.1:0");if err!=nil{g.mu.Unlock();return err}
 host:=listener.Addr().String()
 a:=&googleAttempt{state:state,verifier:verifier,redirect:"http://"+host+"/oauth/callback"}
 a.server=&http.Server{ReadHeaderTimeout:5*time.Second,IdleTimeout:10*time.Second,
  Handler:http.HandlerFunc(func(w http.ResponseWriter,r *http.Request){
   w.Header().Set("Cache-Control","no-store")
   w.Header().Set("Referrer-Policy","no-referrer")
   w.Header().Set("X-Content-Type-Options","nosniff")
   if r.Method!="GET"||r.Host!=host||r.URL.Path!="/oauth/callback"{http.NotFound(w,r);return}
   q:=r.URL.Query()
   g.mu.Lock()
   valid:=g.attempt==a&&!a.used&&subtle.ConstantTimeCompare([]byte(q.Get("state")),[]byte(a.state))==1
   if valid{a.used=true}
   g.mu.Unlock()
   if !valid{http.Error(w,"Solicitud no válida.",http.StatusBadRequest);return}
   if q.Get("error")!=""||q.Get("code")==""{
    fmt.Fprint(w,"<!doctype html><meta charset=utf-8><title>WitchMusic</title><h1>Acceso cancelado</h1><p>Volvé a WitchMusic.</p>")
    g.finish(a,"",0,"No se concedió acceso de Google.");return
   }
   token,ttl,err:=g.exchange(c,a,q.Get("code"))
   if err!=nil{
    fmt.Fprint(w,"<!doctype html><meta charset=utf-8><title>WitchMusic</title><h1>No se pudo conectar</h1><p>Volvé a WitchMusic y revisá la configuración.</p>")
    g.finish(a,"",0,"Google no pudo completar la autorización. Revisá el cliente, los usuarios de prueba y los permisos.");return
   }
   fmt.Fprint(w,"<!doctype html><meta charset=utf-8><title>WitchMusic</title><h1>Cuenta conectada</h1><p>Ya podés cerrar esta pestaña y volver a WitchMusic.</p>")
   g.finish(a,token,ttl,"YouTube conectado · Solo lectura")
  })}
 g.attempt=a;g.mu.Unlock()
 go a.server.Serve(listener)
 time.AfterFunc(4*time.Minute,func(){
  g.mu.Lock();if g.attempt==a{g.attempt=nil;g.message="Se agotó el tiempo de acceso. Volvé a intentar.";go a.server.Close()};g.mu.Unlock()
 })
 params:=url.Values{"client_id":{c.ID},"redirect_uri":{a.redirect},"response_type":{"code"},"scope":{youtubeScope},
  "state":{a.state},"code_challenge":{challengeFor(a.verifier)},"code_challenge_method":{"S256"},"prompt":{"select_account"},"access_type":{"online"}}
 if err:=g.open("https://accounts.google.com/o/oauth2/v2/auth?"+params.Encode());err!=nil{
  g.finish(a,"",0,"No se pudo abrir el navegador del sistema.");return err
 }
 return nil
}
func (g *googleAuth) exchange(c googleClient,a *googleAttempt,code string)(string,int,error){
 if len(code)>4096{return "",0,errors.New("invalid code")}
 body:=url.Values{"client_id":{c.ID},"client_secret":{c.Secret},"code":{code},"code_verifier":{a.verifier},"redirect_uri":{a.redirect},"grant_type":{"authorization_code"}}
 r,err:=g.http.PostForm(g.tokenURL,body);if err!=nil{return "",0,err};defer r.Body.Close()
 var t struct{Token string `json:"access_token"`;Type string `json:"token_type"`;TTL int `json:"expires_in"`;Scope string `json:"scope"`}
 if r.StatusCode!=200||json.NewDecoder(io.LimitReader(r.Body,65536)).Decode(&t)!=nil||t.Token==""||!strings.EqualFold(t.Type,"Bearer")||t.TTL<30||t.TTL>86400{
  return "",0,errors.New("authorization rejected")
 }
 if t.Scope!=""&&!strings.Contains(" "+t.Scope+" "," "+youtubeScope+" "){return "",0,errors.New("scope not granted")}
 return t.Token,t.TTL-10,nil
}
func respondJSON(w http.ResponseWriter,status int,value any){
 w.Header().Set("Content-Type","application/json; charset=utf-8");w.WriteHeader(status);json.NewEncoder(w).Encode(value)
}
func jsonErr(w http.ResponseWriter,status int,message string){respondJSON(w,status,map[string]string{"error":message})}
func (g *googleAuth) serve(w http.ResponseWriter,r *http.Request,appOrigin string){
 w.Header().Set("Cache-Control","no-store")
 w.Header().Set("X-Content-Type-Options","nosniff")
 w.Header().Set("X-Frame-Options","DENY")
 // Only the local UI may initiate operations; no CORS or access from web pages.
 if r.Method!="POST"||r.Header.Get("Origin")!=appOrigin||r.Header.Get("X-WitchMusic")!="1"||!strings.HasPrefix(r.Header.Get("Content-Type"),"application/json"){
  http.Error(w,"Forbidden",http.StatusForbidden);return
 }
 switch strings.TrimPrefix(r.URL.Path,authPath){
 case "status":respondJSON(w,200,g.status())
 case "config":
  raw,err:=io.ReadAll(http.MaxBytesReader(w,r.Body,32768));if err!=nil{jsonErr(w,400,"El archivo JSON no es válido.");return}
  c,err:=parseGoogleClient(raw);if err!=nil{jsonErr(w,400,err.Error());return}
  canonical,_:=json.Marshal(googleFile{Installed:&c})
  if g.save!=nil&&g.save(canonical)!=nil{jsonErr(w,500,"No se pudo guardar la configuración de forma segura.");return}
  g.mu.Lock();g.cancelLocked();g.client=c;g.message="Cliente de Google preparado.";g.mu.Unlock()
  respondJSON(w,200,g.status())
 case "start":
  if err:=g.start();err!=nil{jsonErr(w,400,"No se pudo iniciar Google. Revisá la configuración y el navegador.");return}
  respondJSON(w,200,g.status())
 case "cancel":g.cancel();respondJSON(w,200,g.status())
 case "enable-api","oauth-clients":
  // Never accept a caller-supplied URL or access to Cloud administration.
  page:="https://console.cloud.google.com/apis/library/youtube.googleapis.com"
  if strings.HasSuffix(r.URL.Path,"oauth-clients"){page="https://console.cloud.google.com/auth/clients"}
  if g.open(page)!=nil{jsonErr(w,500,"No se pudo abrir Google Cloud.");return}
  respondJSON(w,200,map[string]bool{"ok":true})
 case "open":
  if g.open("https://music.youtube.com/library")!=nil{jsonErr(w,500,"No se pudo abrir YouTube Music.");return}
  respondJSON(w,200,map[string]bool{"ok":true})
 case "api":g.serveAPI(w,r)
 default:http.NotFound(w,r)
 }
}
var allowedParams=map[string]map[string]bool{
 "channels":{"part":true,"mine":true},
 "playlists":{"part":true,"mine":true,"maxResults":true,"pageToken":true},
 "playlistItems":{"part":true,"playlistId":true,"maxResults":true,"pageToken":true},
 "videos":{"part":true,"myRating":true,"maxResults":true,"pageToken":true},
 "search":{"part":true,"q":true,"type":true,"videoEmbeddable":true,"videoSyndicated":true,"videoCategoryId":true,"maxResults":true,"pageToken":true},
}
func (g *googleAuth) serveAPI(w http.ResponseWriter,r *http.Request){
 var query struct{Resource string `json:"resource"`;Params map[string]string `json:"params"`}
 if json.NewDecoder(http.MaxBytesReader(w,r.Body,8192)).Decode(&query)!=nil{jsonErr(w,400,"Consulta inválida.");return}
 keys,ok:=allowedParams[query.Resource];if !ok{jsonErr(w,400,"Consulta no admitida.");return}
 params:=url.Values{}
 for k,v:=range query.Params{if !keys[k]||len(v)>2048{jsonErr(w,400,"Parámetro no admitido.");return};params.Set(k,v)}
 params.Set("part","snippet")
 g.mu.Lock();token:=g.token;if time.Now().After(g.expires){token="";g.token=""};g.mu.Unlock()
 if token==""{jsonErr(w,401,"Iniciá sesión con Google.");return}
 req,err:=http.NewRequestWithContext(r.Context(),"GET",g.apiURL+query.Resource+"?"+params.Encode(),nil)
 if err!=nil{jsonErr(w,400,"Consulta inválida.");return}
 req.Header.Set("Authorization","Bearer "+token)
 res,err:=g.http.Do(req);if err!=nil{jsonErr(w,502,"No se pudo contactar YouTube.");return};defer res.Body.Close()
 if res.StatusCode==401{g.mu.Lock();if g.token==token{g.token="";g.message="La sesión venció. Volvé a iniciar sesión."};g.mu.Unlock()}
 w.Header().Set("Content-Type","application/json; charset=utf-8");w.WriteHeader(res.StatusCode)
 io.Copy(w,io.LimitReader(res.Body,4*1024*1024))
}

