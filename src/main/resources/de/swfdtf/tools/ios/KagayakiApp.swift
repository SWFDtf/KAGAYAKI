// Von KAGAYAKI erzeugt (./gradlew buildIos): WKWebView-Huelle um den Web-Build im Ordner "web".
import AVFoundation
import SwiftUI
import UniformTypeIdentifiers
import WebKit

@main
struct KagayakiApp: App {
    // Kategorie aus kagayaki.toml (audio_session); "ambient" respektiert den Stummschalter.
    init() {
        try? AVAudioSession.sharedInstance().setCategory(.@AUDIO_SESSION@)
    }

    var body: some Scene {
        WindowGroup {
            GameView()
                .background(Color.black.ignoresSafeArea())
                .statusBarHidden()
                .persistentSystemOverlays(.hidden)
        }
    }
}

struct GameView: UIViewRepresentable {
    func makeCoordinator() -> HostBridge { HostBridge() }

    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        configuration.userContentController.addScriptMessageHandler(context.coordinator, contentWorld: .page,
                                                                    name: "kagayaki")
        configuration.userContentController.addUserScript(
            WKUserScript(source: HostBridge.script, injectionTime: .atDocumentStart, forMainFrameOnly: true))
        // Feste Herkunft kagayaki://localhost: daran haengen die Spielstaende (IndexedDB).
        configuration.setURLSchemeHandler(BundleSchemeHandler(), forURLScheme: "kagayaki")
        configuration.websiteDataStore = .default()
        configuration.allowsInlineMediaPlayback = true
        configuration.mediaTypesRequiringUserActionForPlayback = []
        let view = WKWebView(frame: .zero, configuration: configuration)
        view.isOpaque = false
        view.backgroundColor = .black
        view.scrollView.backgroundColor = .black
        view.scrollView.bounces = false
        view.scrollView.contentInsetAdjustmentBehavior = .never
        #if DEBUG
        view.isInspectable = true
        #endif
        context.coordinator.attach(view)
        view.load(URLRequest(url: URL(string: "kagayaki://localhost/index.html")!))
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {}
}

/// window.KagayakiHost: Zwischenablage, Bildrate und Speicherwarnung.
final class HostBridge: NSObject, WKScriptMessageHandlerWithReply {
    // WebKit verwaltet die Audiositzung der Seite selbst, daher zusaetzlich navigator.audioSession.
    static let script = """
    if (navigator.audioSession) { navigator.audioSession.type = '@AUDIO_SESSION@'; }
    const post = (...message) => window.webkit.messageHandlers.kagayaki.postMessage(message);
    window.KagayakiHost = {
      copy: text => post('copy', text),
      paste: () => post('paste'),
      maxRefreshRate: () => post('maxRefreshRate'),
      setFrameRateRange: (minimum, maximum, preferred) => post('frameRate', minimum, maximum, preferred)
    };
    """

    private weak var view: WKWebView?
    private var link: CADisplayLink?

    func attach(_ view: WKWebView) {
        self.view = view
        link = CADisplayLink(target: self, selector: #selector(tick))
        link?.add(to: .main, forMode: .common)
        NotificationCenter.default.addObserver(self, selector: #selector(memoryWarning),
                                               name: UIApplication.didReceiveMemoryWarningNotification, object: nil)
    }

    @objc private func tick() {}

    @objc private func memoryWarning() {
        view?.evaluateJavaScript("window.kagayakiMemoryWarning && window.kagayakiMemoryWarning()")
    }

    func userContentController(_ controller: WKUserContentController, didReceive message: WKScriptMessage,
                               replyHandler: @escaping (Any?, String?) -> Void) {
        let body = message.body as? [Any] ?? []
        switch body.first as? String {
        case "copy":
            UIPasteboard.general.string = body.count > 1 ? body[1] as? String : nil
            replyHandler(nil, nil)
        case "paste":
            replyHandler(UIPasteboard.general.string, nil)
        case "maxRefreshRate":
            replyHandler(UIScreen.main.maximumFramesPerSecond, nil)
        case "frameRate":
            let rates = body.dropFirst().compactMap { ($0 as? NSNumber)?.floatValue }
            if rates.count == 3 {
                link?.preferredFrameRateRange = CAFrameRateRange(minimum: rates[0], maximum: rates[1],
                                                                 preferred: rates[2])
            }
            replyHandler(nil, nil)
        default:
            replyHandler(nil, "unbekannt")
        }
    }
}

/// Liefert die Dateien aus dem Ordner "web" des App-Bundles aus.
final class BundleSchemeHandler: NSObject, WKURLSchemeHandler {
    private let root = Bundle.main.bundleURL.appendingPathComponent("web").standardizedFileURL

    func webView(_ webView: WKWebView, start task: WKURLSchemeTask) {
        let url = task.request.url!
        let file = root.appendingPathComponent(url.path).standardizedFileURL
        let data = file.path.hasPrefix(root.path + "/") ? try? Data(contentsOf: file) : nil
        let headers = [
            "Content-Type": Self.mimeType(file.pathExtension),
            "Content-Length": String(data?.count ?? 0),
        ]
        task.didReceive(HTTPURLResponse(url: url, statusCode: data == nil ? 404 : 200,
                                        httpVersion: "HTTP/1.1", headerFields: headers)!)
        task.didReceive(data ?? Data())
        task.didFinish()
    }

    // start antwortet synchron, es gibt nichts abzubrechen.
    func webView(_ webView: WKWebView, stop task: WKURLSchemeTask) {}

    private static func mimeType(_ pathExtension: String) -> String {
        switch pathExtension.lowercased() {
        case "html": return "text/html; charset=utf-8"
        case "js": return "text/javascript; charset=utf-8"
        case "wasm": return "application/wasm"
        case "txt", "vjava": return "text/plain; charset=utf-8"
        default:
            return UTType(filenameExtension: pathExtension)?.preferredMIMEType ?? "application/octet-stream"
        }
    }
}
