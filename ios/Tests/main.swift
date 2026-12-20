import Foundation

// Exercise the real Foundation policy, not a second implementation.
func expect(_ ok: @autoclosure ()->Bool, _ note: String) {
    if !ok() { fatalError("Failed: \(note)") }
}
let a = PortalOrigin(" HTTPS://Office.Example.com:443/ ")!
expect(a.base.absoluteString == "https://office.example.com", "canonical origin")
expect(a.entry.absoluteString == "https://office.example.com/mobile/", "entry")
expect(a.trusts(URL(string:"https://OFFICE.example.com/mobile/#/login")), "SPA route")
expect(a.trusts(URL(string:"https://office.example.com:443/item/2?q=a")), "explicit default port")
for link in ["http://office.example.com/mobile/","https://other.example.com/mobile/","https://office.example.com.evil.test/","https://u@office.example.com/","https://office.example.com:444/","file:///var/mobile","javascript:alert(1)","data:text/plain,x","https://office.example.com./"] {
    expect(!a.trusts(URL(string:link)), link)
}
for invalid in ["https://","https://a.test/path","https://a.test?x","https://a.test/#hash","https://p@a.test","http://a.test","ftp://a.test","https://a..test","https://-bad.test","https://a.test:0","https://a.test:65536","not a url","https://office.example.com\\@evil.test"] {
    expect(PortalOrigin(invalid) == nil, invalid)
}
let b=PortalOrigin("https://office.example.com:8443")!
expect(b.trusts(URL(string:"https://office.example.com:8443/mobile/")), "matching custom port")
expect(!b.trusts(a.entry), "other port")
print("Origin policy tests passed.")
