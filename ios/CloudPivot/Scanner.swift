import UIKit
import AVFoundation

final class Scanner: UIViewController, AVCaptureMetadataOutputObjectsDelegate {
    let accept: (String) -> Void
    private let capture = AVCaptureSession()
    private let queue = DispatchQueue(label: "cloudpivot.scan")
    private var prepared = false   // capture queue only
    private var done = false
    private var live = false
    private lazy var preview = AVCaptureVideoPreviewLayer(session: capture)
    private let notice = UILabel()
    init(accept: @escaping (String) -> Void) { self.accept = accept; super.init(nibName: nil, bundle: nil) }
    required init?(coder: NSCoder) { fatalError("init(coder:) not supported") }
    override func viewDidLoad() {
        super.viewDidLoad(); title = "扫一扫"; view.backgroundColor = .black
        navigationItem.leftBarButtonItem = UIBarButtonItem(barButtonSystemItem: .close, target: self, action: #selector(close))
        preview.videoGravity = .resizeAspectFill; view.layer.addSublayer(preview)
        notice.text = "将公司云枢二维码放入画面"; notice.textColor = .white; notice.backgroundColor = .black.withAlphaComponent(0.68)
        notice.textAlignment = .center; notice.numberOfLines = 0; notice.layer.cornerRadius = 12; notice.clipsToBounds = true
        notice.translatesAutoresizingMaskIntoConstraints = false; view.addSubview(notice)
        NSLayoutConstraint.activate([notice.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 20),notice.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -20),notice.bottomAnchor.constraint(equalTo: view.safeAreaLayoutGuide.bottomAnchor, constant: -20),notice.heightAnchor.constraint(greaterThanOrEqualToConstant: 50)])
    }
    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews(); preview.frame = view.bounds
        if let c = preview.connection, c.isVideoOrientationSupported {
            switch view.window?.windowScene?.interfaceOrientation {
            case .landscapeLeft: c.videoOrientation = .landscapeLeft
            case .landscapeRight: c.videoOrientation = .landscapeRight
            case .portraitUpsideDown: c.videoOrientation = .portraitUpsideDown
            default: c.videoOrientation = .portrait
            }
        }
    }
    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated); live = true
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized: startCamera()
        case .notDetermined: AVCaptureDevice.requestAccess(for: .video) { [weak self] allowed in
            DispatchQueue.main.async { guard let self, self.live else { return }; if allowed { self.startCamera() } else { self.denied() } }
        }
        default: denied()
        }
    }
    private func denied() { notice.text = "无相机权限。请在系统设置中为云枢开启相机。" }
    private func startCamera() {
        queue.async { [weak self] in
            guard let self else { return }
            if !self.prepared {
                self.capture.beginConfiguration()
                guard let cam = AVCaptureDevice.default(for: .video), let input = try? AVCaptureDeviceInput(device: cam), self.capture.canAddInput(input) else { self.capture.commitConfiguration(); self.cameraUnavailable(); return }
                self.capture.addInput(input)
                let out = AVCaptureMetadataOutput()
                guard self.capture.canAddOutput(out) else { self.capture.removeInput(input); self.capture.commitConfiguration(); self.cameraUnavailable(); return }
                self.capture.addOutput(out); out.setMetadataObjectsDelegate(self, queue: .main)
                guard out.availableMetadataObjectTypes.contains(.qr) else { self.capture.removeOutput(out); self.capture.removeInput(input); self.capture.commitConfiguration(); self.cameraUnavailable(); return }
                out.metadataObjectTypes = [.qr]; self.capture.commitConfiguration(); self.prepared = true
            }
            if !self.capture.isRunning { self.capture.startRunning() }
        }
    }
    private func cameraUnavailable() { DispatchQueue.main.async { self.notice.text = "此设备没有可用相机，请在 iPhone 真机上扫码。" } }
    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated); live = false
        queue.async { [capture] in if capture.isRunning { capture.stopRunning() } }
    }
    @objc private func close() { done = true; dismiss(animated: true) }
    func metadataOutput(_ output: AVCaptureMetadataOutput, didOutput objects: [AVMetadataObject], from connection: AVCaptureConnection) {
        guard live, !done, let code = objects.compactMap({ ($0 as? AVMetadataMachineReadableCodeObject)?.stringValue }).first else { return }
        done = true; dismiss(animated: true) { self.accept(code) }
    }
}
