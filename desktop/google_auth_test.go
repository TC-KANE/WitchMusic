package main

import (
 "encoding/json"
 "io"
 "net/http"
 "net/http/httptest"
 "net/url"
 "strings"
 "sync/atomic"
 "testing"
 "time"
)

const mockClient = `{"installed":{"client_id":"test-app.apps.googleusercontent.com","client_secret":"test-not-a-real-secret","auth_uri":"https://ignored.invalid/"}}`
func TestDesktopClientAndPKCE(t *testing.T){
 if _,err:=parseGoogleClient([]byte(mockClient));err!=nil{t.Fatal(err)}
 if _,err:=parseGoogleClient([]byte(`{"web":{"client_id":"x.apps.googleusercontent.com","client_secret":"bad"}}`));err==nil{t.Fatal("web client accepted")}
 if _,err:=parseGoogleClient([]byte(`{"installed":{"client_id":"not-google","client_secret":"bad"}}`));err==nil{t.Fatal("invalid client accepted")}
 if got:=challengeFor("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk");got!="E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"{t.Fatal("PKCE vector mismatch",got)}
}
func localRequest(g *googleAuth,path,body,origin string,header bool)*httptest.ResponseRecorder{
 r:=httptest.NewRequest("POST","http://127.0.0.1:47863"+authPath+path,strings.NewReader(body))
 r.Header.Set("Origin",origin);r.Header.Set("Content-Type","application/json")
 if header{r.Header.Set("X-WitchMusic","1")}
 w:=httptest.NewRecorder();g.serve(w,r,"http://127.0.0.1:47863");return w
}
func TestGoogleFlowStateAndReadOnlyAPI(t *testing.T){
 var authURL atomic.Value
 g:=newGoogleAuth([]byte(mockClient),func(u string)error{authURL.Store(u);return nil},nil)
 defer g.cancel()
 var calls atomic.Int32
 tokenService:=httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter,r *http.Request){
  calls.Add(1);r.ParseForm()
  if r.Method!="POST"||r.Form.Get("grant_type")!="authorization_code"||r.Form.Get("code")!="local-test-code"||
   r.Form.Get("client_id")!="test-app.apps.googleusercontent.com"{t.Error("exchange form invalid")}
  a,_:=url.Parse(authURL.Load().(string))
  if challengeFor(r.Form.Get("code_verifier"))!=a.Query().Get("code_challenge"){t.Error("PKCE mismatch")}
  if r.Form.Get("redirect_uri")!=a.Query().Get("redirect_uri"){t.Error("redirect mismatch")}
  w.Header().Set("Content-Type","application/json")
  io.WriteString(w,`{"access_token":"local-test-token","token_type":"Bearer","expires_in":3600,"scope":"https://www.googleapis.com/auth/youtube.readonly"}`)
 }))
 defer tokenService.Close()
 g.tokenURL=tokenService.URL
 if err:=g.start();err!=nil{t.Fatal(err)}
 p,e:=url.Parse(authURL.Load().(string));if e!=nil{t.Fatal(e)}
 if p.Host!="accounts.google.com"||p.Query().Get("code_challenge_method")!="S256"||p.Query().Get("scope")!=youtubeScope{t.Fatal("unexpected authorize URL")}
 callback:=p.Query().Get("redirect_uri")
 if !strings.HasPrefix(callback,"http://127.0.0.1:"){t.Fatal("non-loopback callback",callback)}
 leak,err:=http.Get(callback+"?state=wrong&code=local-test-code")
 if err!=nil{t.Fatal(err)};leak.Body.Close()
 if leak.StatusCode!=400||calls.Load()!=0{t.Fatal("invalid state accepted")}
 ok,err:=http.Get(callback+"?"+url.Values{"state":{p.Query().Get("state")},"code":{"local-test-code"}}.Encode())
 if err!=nil{t.Fatal(err)};io.ReadAll(ok.Body);ok.Body.Close()
 if !g.status().Connected||calls.Load()!=1{t.Fatal("authorization not consumed once")}
 status:=localRequest(g,"status","{}","http://127.0.0.1:47863",true)
 if status.Code!=200||strings.Contains(status.Body.String(),"local-test-token"){t.Fatal("status failed or leaked credential")}
 apiCalls:=atomic.Int32{}
 api:=httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter,r *http.Request){
  apiCalls.Add(1)
  if r.Method!="GET"||r.URL.Path!="/playlists"||r.Header.Get("Authorization")!="Bearer local-test-token"{t.Error("API call invalid")}
  w.Header().Set("Content-Type","application/json");io.WriteString(w,`{"items":[]}`)
 }))
 defer api.Close();g.apiURL=api.URL+"/"
 body:=`{"resource":"playlists","params":{"mine":"true","part":"snippet"}}`
 if got:=localRequest(g,"api",body,"https://example.invalid",true);got.Code!=403{t.Fatal("cross-origin access allowed")}
 if got:=localRequest(g,"api",body,"http://127.0.0.1:47863",false);got.Code!=403{t.Fatal("missing CSRF header accepted")}
 if got:=localRequest(g,"api",`{"resource":"../../token","params":{}}`,"http://127.0.0.1:47863",true);got.Code!=400{t.Fatal("unapproved resource accepted")}
 if got:=localRequest(g,"api",body,"http://127.0.0.1:47863",true);got.Code!=200||apiCalls.Load()!=1{t.Fatal("read-only API proxy failed")}
 g.cancel()
 if got:=localRequest(g,"api",body,"http://127.0.0.1:47863",true);got.Code!=401{t.Fatal("session not cleared")}
}
func TestConfigAndExpiredToken(t *testing.T){
 var saved []byte
 g:=newGoogleAuth(nil,func(string)error{return nil},func(raw []byte)error{saved=append([]byte(nil),raw...);return nil})
 bad:=localRequest(g,"config",`{"web":{}}`,"http://127.0.0.1:47863",true)
 if bad.Code!=400||saved!=nil{t.Fatal("invalid config stored")}
 good:=localRequest(g,"config",mockClient,"http://127.0.0.1:47863",true)
 var s googleStatus
 if good.Code!=200||json.Unmarshal(good.Body.Bytes(),&s)!=nil||!s.Configured||len(saved)==0||strings.Contains(good.Body.String(),"test-not-a-real-secret"){t.Fatal("config state invalid")}
 g.token="expired";g.expires=time.Now().Add(-time.Second)
 if g.status().Connected||g.token!=""{t.Fatal("expiration failed")}
}

func TestOfficialCloudLinks(t *testing.T){
 var opened string
 g:=newGoogleAuth(nil,func(u string)error{opened=u;return nil},nil)
 origin:="http://127.0.0.1:47863"
 if r:=localRequest(g,"enable-api","{}",origin,true);r.Code!=200||opened!="https://console.cloud.google.com/apis/library/youtube.googleapis.com"{t.Fatal("incorrect API console destination")}
 if r:=localRequest(g,"oauth-clients",`{"url":"https://example.invalid"}`,origin,true);r.Code!=200||opened!="https://console.cloud.google.com/auth/clients"{t.Fatal("incorrect clients console destination")}
 if r:=localRequest(g,"oauth-clients","{}","https://example.invalid",true);r.Code!=403{t.Fatal("cross-origin navigation allowed")}
}
