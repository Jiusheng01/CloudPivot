import Foundation

/// Only an explicitly configured HTTPS origin may host the work portal. Paths and fragments are
/// preserved on internal links; never pass the portal's cookies or original request to another app.
struct PortalOrigin: Equatable {
    let base: URL
    static let standard = PortalOrigin("https://zc.quanlianbao.cn")!
    init?(_ server: String) {
        let s = server.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !s.contains("\\"), s.rangeOfCharacter(from: .whitespacesAndNewlines) == nil,
              var c = URLComponents(string: s), c.scheme?.lowercased() == "https",
              c.user == nil, c.password == nil, c.query == nil, c.fragment == nil,
              c.path.isEmpty || c.path == "/", let h = c.host?.lowercased(), !h.isEmpty,
              h.utf8.count <= 253, !h.contains("%"), !h.hasSuffix("."),
              h.split(separator: ".", omittingEmptySubsequences: false).allSatisfy({ part in
                !part.isEmpty && part.count <= 63 && part.first != "-" && part.last != "-" &&
                part.utf8.allSatisfy { (97...122).contains($0) || (48...57).contains($0) || $0 == 45 }
              }), (1...65535).contains(c.port ?? 443) else { return nil }
        c.host = h; c.scheme = "https"; c.path = ""
        if c.port == 443 { c.port = nil }
        guard let u = c.url else { return nil }
        base = u
    }
    var entry: URL { base.appendingPathComponent("mobile", isDirectory: true) }
    func trusts(_ u: URL?) -> Bool {
        guard let u, let c = URLComponents(url: u, resolvingAgainstBaseURL: false),
              c.scheme?.lowercased() == "https", c.user == nil, c.password == nil,
              c.host?.lowercased() == base.host?.lowercased(),
              (c.port ?? 443) == (base.port ?? 443) else { return false }
        return true
    }
}
