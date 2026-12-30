//go:build windows

package main

import(
 "errors"
 "os"
 "path/filepath"
 "runtime"
 "unsafe"
 "golang.org/x/sys/windows"
)
type dpapiBlob struct { size uint32; data *byte }
var crypt32=windows.NewLazySystemDLL("crypt32.dll")
var protectData=crypt32.NewProc("CryptProtectData")
var unprotectData=crypt32.NewProc("CryptUnprotectData")
var localFree=windows.NewLazySystemDLL("kernel32.dll").NewProc("LocalFree")
func dpapi(raw []byte,encrypt bool)([]byte,error){
 if len(raw)==0||len(raw)>65536{return nil,errors.New("invalid config")}
 input:=dpapiBlob{uint32(len(raw)),&raw[0]};var output dpapiBlob
 proc:=unprotectData;if encrypt{proc=protectData}
 result,_,err:=proc.Call(uintptr(unsafe.Pointer(&input)),0,0,0,0,1,uintptr(unsafe.Pointer(&output)))
 runtime.KeepAlive(raw)
 if result==0{return nil,err}
 defer localFree.Call(uintptr(unsafe.Pointer(output.data)))
 if output.data==nil||output.size==0||output.size>65536{return nil,errors.New("invalid protected config")}
 return append([]byte(nil),unsafe.Slice(output.data,int(output.size))...),nil
}
func saveGoogleConfig(path string,raw []byte)error{
 sealed,err:=dpapi(raw,true);if err!=nil{return err}
 if err:=os.MkdirAll(filepath.Dir(path),0700);err!=nil{return err}
 return os.WriteFile(path,sealed,0600)
}
func loadGoogleConfig(path string)[]byte{
 b,err:=os.ReadFile(path);if err!=nil{return nil}
 raw,err:=dpapi(b,false);if err!=nil{return nil}
 return raw
}
