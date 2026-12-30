//go:build windows

package main

import (
 "embed"
 "io/fs"
 "net"
 "net/http"
 "os"
 "path/filepath"
 "runtime"
 "strings"
 "os/exec"
 "time"

 webview "github.com/jchv/go-webview2"
 "golang.org/x/sys/windows"
)

//go:embed web
var assets embed.FS

func alert(text string) {
 title,_ := windows.UTF16PtrFromString("WitchMusic")
 message,_ := windows.UTF16PtrFromString(text)
 windows.MessageBox(0,message,title,0x30)
}

func main() {
 runtime.LockOSThread()
 root:=os.Getenv("LOCALAPPDATA")
 if root=="" { alert("No se encontró la carpeta local del usuario."); return }
 const address="127.0.0.1:47863"
 ln,err:=net.Listen("tcp4",address)
 if err!=nil { alert("WitchMusic ya está abierto o su puerto local está ocupado."); return }
 defer ln.Close()
 web,err:=fs.Sub(assets,"web")
 if err!=nil { alert("No se encontró la interfaz de WitchMusic.");return }
 handler:=http.FileServer(http.FS(web))
 configPath:=filepath.Join(root,"THE COVENANT","WitchMusic","google-client.dpapi")
 openBrowser:=func(url string)error{
  // The system browser is required for Google OAuth; never embed credentials.
  cmd:=exec.Command("rundll32.exe","url.dll,FileProtocolHandler",url)
  if err:=cmd.Start();err!=nil{return err};go cmd.Wait();return nil
 }
 google:=newGoogleAuth(loadGoogleConfig(configPath),openBrowser,func(raw []byte)error{return saveGoogleConfig(configPath,raw)})
 defer google.cancel()
 server:=http.Server{
  ReadHeaderTimeout:5*time.Second, IdleTimeout:30*time.Second,
  Handler:http.HandlerFunc(func(w http.ResponseWriter,r *http.Request){
    if r.Host!=address {
     http.NotFound(w,r);return
    }
    if strings.HasPrefix(r.URL.Path,authPath){google.serve(w,r,"http://"+address);return}
    if r.Method!="GET" && r.Method!="HEAD" {
     http.NotFound(w,r);return
    }
    w.Header().Set("X-Content-Type-Options","nosniff")
    w.Header().Set("X-Frame-Options","DENY")
    w.Header().Set("Cache-Control","no-cache")
    handler.ServeHTTP(w,r)
  }),
 }
 go server.Serve(ln)
 defer server.Close()
 win:=webview.NewWithOptions(webview.WebViewOptions{
  DataPath:filepath.Join(root,"THE COVENANT","WitchMusic","Profile"),
  AutoFocus:true,
  WindowOptions:webview.WindowOptions{Title:"WitchMusic",IconId:1,Width:1220,Height:800,Center:true},
 })
 if win==nil { alert("Instalá Microsoft Edge WebView2 Runtime para abrir WitchMusic.");return }
 defer win.Destroy()
 win.SetSize(480,560,webview.HintMin)
 win.Navigate("http://"+address+"/")
 win.Run()
}
