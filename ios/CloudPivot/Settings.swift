import UIKit

final class SettingsController: UITableViewController {
    private let origin: PortalOrigin
    private let change: (PortalOrigin)->Void
    private let clear: ()->Void
    private let logout: ()->Void
    init(origin: PortalOrigin, change:@escaping (PortalOrigin)->Void, clear:@escaping ()->Void, logout:@escaping ()->Void) {
        self.origin=origin; self.change=change; self.clear=clear; self.logout=logout
        super.init(style:.insetGrouped)
    }
    required init?(coder:NSCoder) { fatalError("init(coder:) not supported") }
    override func viewDidLoad() {
        super.viewDidLoad(); title="设置"
        navigationItem.leftBarButtonItem=UIBarButtonItem(barButtonSystemItem:.close,target:self,action:#selector(close))
    }
    @objc private func close() { dismiss(animated:true) }
    override func numberOfSections(in tableView:UITableView)->Int { 2 }
    override func tableView(_ tableView:UITableView,numberOfRowsInSection section:Int)->Int { section==0 ? 1:2 }
    override func tableView(_ tableView:UITableView,titleForHeaderInSection section:Int)->String? { section==0 ? "公司服务器":"本机数据" }
    override func tableView(_ tableView:UITableView,titleForFooterInSection section:Int)->String? {
        section==0 ? "仅填写公司管理员确认的 HTTPS 地址。入口路径 /mobile/ 会自动添加。":"清除缓存保留登录；清除会话会移除本机该 App 的网页账号状态，不代表撤销其他设备上的登录。"
    }
    override func tableView(_ tableView:UITableView,cellForRowAt p:IndexPath)->UITableViewCell {
        let cell=UITableViewCell(style:.subtitle,reuseIdentifier:nil)
        if p.section==0 { cell.textLabel?.text="服务器地址"; cell.detailTextLabel?.text=origin.base.absoluteString; cell.accessoryType = .disclosureIndicator }
        else { cell.textLabel?.text=p.row==0 ? "清除网页缓存":"退出并清除本机登录"; if p.row==1 {cell.textLabel?.textColor = .systemRed} }
        return cell
    }
    override func tableView(_ tableView:UITableView,didSelectRowAt p:IndexPath) {
        tableView.deselectRow(at:p,animated:true)
        if p.section==0 { serverInput() }
        else if p.row==0 { dismiss(animated:true,completion:clear) }
        else { confirm("退出本机登录？","下次打开时需重新登录。",action:logout) }
    }
    private func serverInput() {
        let a=UIAlertController(title:"公司服务器",message:"输入 HTTPS 源地址，不要附加路径或账号。",preferredStyle:.alert)
        a.addTextField { f in f.text=self.origin.base.absoluteString; f.keyboardType = .URL; f.autocorrectionType = .no; f.autocapitalizationType = .none }
        a.addAction(UIAlertAction(title:"取消",style:.cancel))
        a.addAction(UIAlertAction(title:"继续",style:.default){ [weak self,weak a] _ in
            guard let self else { return }
            let candidate=PortalOrigin(a?.textFields?.first?.text ?? "")
            DispatchQueue.main.async {
                if let candidate {
                    if candidate != self.origin { self.confirm("切换至 \(candidate.base.absoluteString)？","将先移除旧服务器的本机登录和网页数据。"){ self.change(candidate) } }
                } else {
                    let err=UIAlertController(title:"地址无效",message:"示例：https://office.example.com；也可指定 HTTPS 端口。",preferredStyle:.alert)
                    err.addAction(UIAlertAction(title:"好",style:.default)); self.present(err,animated:true)
                }
            }
        }); present(a,animated:true)
    }
    private func confirm(_ title:String,_ text:String,action:@escaping ()->Void) {
        let a=UIAlertController(title:title,message:text,preferredStyle:.alert); a.addAction(UIAlertAction(title:"取消",style:.cancel))
        a.addAction(UIAlertAction(title:"确认",style:.destructive){ [weak self] _ in self?.navigationController?.presentingViewController?.dismiss(animated:true,completion:action) }); present(a,animated:true)
    }
}
